"""Render an original cry, three takes, for every bundled Spectrobe with the v2 vocal engine.

Each voice is designed from the species' element (timbre), model size (pitch, mouth size, length),
companion pace (tempo) and a call shape picked to suit the creature. Komainu and Spiko keep their
hand-tuned v2 designs. No recording is read: everything is synthesized here.

Usage: python synth_all.py <output folder>   -> <output>/<species>/cry_1.ogg … cry_3.ogg
"""
import sys
import zlib
from pathlib import Path

import numpy as np
import soundfile as sf

sys.path.insert(0, str(Path(__file__).parent))
from synth_cries_v2 import RATE, render, finish, komainu, spiko  # noqa: E402

# key: (element, size 0 small..1 large, pace, shape)
SPECIES = {
    'aoi': ('flash', 0.25, 1.12, 'chirp2'),
    'bartor': ('aurora', 0.55, 0.95, 'growl'),
    'danawa': ('corona', 0.35, 1.0, 'arch'),
    'dongor': ('corona', 0.95, 0.85, 'growl'),
    'gejio': ('aurora', 0.35, 1.0, 'rise'),
    'grilda': ('aurora', 0.8, 0.95, 'fall'),
    'harumi': ('flash', 0.3, 1.05, 'trill'),
    'inkana': ('corona', 0.85, 0.94, 'roar'),
    'kasumi': ('flash', 0.3, 1.1, 'chirp2'),
    'kubaku': ('aurora', 0.6, 1.0, 'chirp2'),
    'masetto': ('aurora', 0.7, 0.95, 'fall'),
    'mesa': ('corona', 0.4, 0.95, 'growl'),
    'mossari': ('flash', 0.35, 1.0, 'rise'),
    'nagu': ('flash', 0.45, 1.0, 'trill'),
    'samukabu': ('flash', 0.4, 0.95, 'fall'),
    'segu': ('aurora', 0.6, 0.82, 'hum'),
    'shakin': ('flash', 0.5, 1.04, 'chirp2'),
    'tenkro': ('corona', 0.7, 1.0, 'rise'),
    'vilar': ('corona', 0.9, 1.0, 'arch'),
    'zoza': ('corona', 0.6, 1.04, 'trill'),
}

# mouth shapes (formant frequencies at start, middle, end) per element
TIMBRE = {
    'corona': dict(f1=(650, 900, 600), f2=(1500, 1650, 1200), f3=2600, fry=0.12, jitter=0.012, vib=(6.5, 0.014), lowpass=7500),
    'aurora': dict(f1=(450, 600, 420), f2=(900, 1100, 850), f3=2300, fry=0.0, jitter=0.009, vib=(5.0, 0.010), lowpass=6000),
    'flash': dict(f1=(500, 700, 480), f2=(2100, 2500, 1900), f3=3200, fry=0.0, jitter=0.007, vib=(8.5, 0.020), lowpass=9000),
}


def lerp(a, b, t):
    return a + (b - a) * t


def design(key, take):
    element, size, pace, shape = SPECIES[key]
    tim = TIMBRE[element]
    pitch = [1.0, 1.06, 0.94][take]
    stretch = [1.0, 0.93, 1.08][take]
    peak = [0.5, 0.42, 0.6][take]
    base = lerp(640, 230, size) * pitch          # typical pitch of the call
    mouth = lerp(1.22, 0.82, size)               # small creatures: smaller mouth, higher formants
    length = lerp(0.42, 0.78, size) / pace * stretch
    f1 = [(0, tim['f1'][0] * mouth), (peak, tim['f1'][1] * mouth), (1, tim['f1'][2] * mouth)]
    f2 = [(0, tim['f2'][0] * mouth), (peak, tim['f2'][1] * mouth), (1, tim['f2'][2] * mouth)]
    formants = [(f1, 110, 1.0), (f2, 160, 0.7), ([(0, tim['f3'] * mouth), (1, tim['f3'] * mouth * 0.95)], 230, 0.45),
                ([(0, 3700 * mouth), (1, 3600 * mouth)], 320, 0.12)]
    kw = dict(jitter=tim['jitter'], shimmer=0.06, fry=tim['fry'], aspiration=0.01, lowpass=tim['lowpass'],
              vibrato=tim['vib'], open_q=0.58, seed=zlib.crc32(f'{key}:{take}'.encode()))
    env = [(0, 0), (0.07, 0.6), (0.3, 0.9), (peak, 1.0), (0.78, 0.65), (0.92, 0.25), (1, 0)]

    if shape == 'arch':
        f0 = [(0, base * 0.8), (peak, base * 1.45), (1, base * 0.75)]
        return render(length, f0, env, formants, **kw)
    if shape == 'rise':
        f0 = [(0, base * 0.75), (0.6, base * 1.1), (1, base * 1.5)]
        env = [(0, 0), (0.1, 0.55), (0.5, 0.85), (0.85, 1.0), (0.95, 0.5), (1, 0)]
        return render(length * 0.9, f0, env, formants, **kw)
    if shape == 'fall':
        f0 = [(0, base * 1.5), (0.3, base * 1.25), (1, base * 0.7)]
        env = [(0, 0), (0.05, 0.9), (0.2, 1.0), (0.7, 0.6), (0.9, 0.25), (1, 0)]
        return render(length, f0, env, formants, **kw)
    if shape == 'trill':
        kw['vibrato'] = (13.0 + 3 * size, 0.07)
        f0 = [(0, base * 0.95), (peak, base * 1.25), (1, base * 0.9)]
        return render(length * 1.1, f0, env, formants, **kw)
    if shape in ('growl', 'roar'):
        low = base * (0.38 if shape == 'growl' else 0.55)
        kw.update(fry=0.45 if shape == 'growl' else 0.25, jitter=0.03, shimmer=0.12, lowpass=min(tim['lowpass'], 5500))
        f0 = [(0, low * 0.8), (peak, low * 1.35), (1, low * 0.85)]
        env = [(0, 0), (0.1, 0.6), (0.3, 1.0), (0.75, 0.9), (0.92, 0.45), (1, 0)]
        return render(length * 1.1, f0, env, formants, **kw)
    if shape == 'hum':
        f0 = [(0, base * 0.55), (0.5, base * 0.68), (1, base * 0.5)]
        kw.update(vibrato=(4.0, 0.02), lowpass=4500)
        env = [(0, 0), (0.2, 0.7), (0.5, 1.0), (0.8, 0.75), (1, 0)]
        return render(length * 1.3, f0, env, formants, **kw)
    if shape == 'chirp2':
        gap = np.zeros(int(0.045 * RATE))
        a = render(length * 0.42, [(0, base * 1.0), (0.6, base * 1.5), (1, base * 1.2)],
                   [(0, 0), (0.15, 1.0), (0.7, 0.8), (1, 0)], formants, **kw)
        kw['seed'] += 1
        b = render(length * 0.5, [(0, base * 1.1), (0.4, base * 1.65), (1, base * 0.95)],
                   [(0, 0), (0.12, 0.9), (0.6, 1.0), (1, 0)], formants, **kw)
        return np.concatenate([a * 0.85, gap, b])
    raise ValueError(shape)


if __name__ == '__main__':
    out = Path(sys.argv[1])
    takes = [dict(seed=1), dict(pitch=1.07, length=0.92, peak_at=0.45, seed=2),
             dict(pitch=0.94, length=1.08, peak_at=0.58, seed=3)]
    for key in sorted(list(SPECIES) + ['komainu', 'spiko']):
        folder = out / key
        folder.mkdir(parents=True, exist_ok=True)
        for i in range(3):
            if key == 'komainu':
                x = komainu(**takes[i])
            elif key == 'spiko':
                x = spiko(**takes[i])
            else:
                x = design(key, i)
            sf.write(folder / f'cry_{i + 1}.ogg', finish(x), RATE, format='OGG', subtype='VORBIS')
        print(key, 'ok')
