"""Composes the vortex raid's battle music from scratch (no samples, no recordings): a dark, driving loop in
D minor at 128 BPM. Bass pulse, pads, drums, an arpeggio and a lead motif enter in three sections, and the reverb
tail wraps around so the end flows back into the start without a seam.

Usage (from the repository root):
    python art/music-synth/raid_music.py [output.ogg]
Default output: src/main/resources/assets/spectrobesreforged/sounds/music/raid.ogg. Deterministic.
"""
import sys
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfilt

SR = 44100
BPM = 128
BEAT = 60 / BPM
BAR = 4 * BEAT
BARS = 24
ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'src/main/resources/assets/spectrobesreforged/sounds/music/raid.ogg'
rng = np.random.default_rng(20261229)


def hz(midi):
    return 440 * 2 ** ((midi - 69) / 12)


def t(seconds):
    return np.arange(int(SR * seconds)) / SR


def low(x, f, order=2):
    return sosfilt(butter(order, f, btype='low', fs=SR, output='sos'), x)


def high(x, f, order=2):
    return sosfilt(butter(order, f, btype='high', fs=SR, output='sos'), x)


def band(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], btype='band', fs=SR, output='sos'), x)


def env(seconds, a=.005, d=.1, s=.6, r=.1):
    n = int(SR * seconds)
    e = np.full(n, s)
    na, nd, nr = int(a * SR), int(d * SR), int(r * SR)
    na = min(na, n); e[:na] = np.linspace(0, 1, na)
    nd = min(nd, n - na)
    if nd > 0: e[na:na + nd] = np.linspace(1, s, nd)
    nr = min(nr, n)
    if nr > 0: e[-nr:] *= np.linspace(1, 0, nr)
    return e


def saw(freq, seconds, detune=0.0):
    x = t(seconds)
    out = np.zeros_like(x)
    for d in ((-detune, 0, detune) if detune else (0,)):
        f = freq * (1 + d)
        out += sum(np.sin(2 * np.pi * f * k * x) / k for k in range(1, int(min(16, 8000 / f)) + 1))
    return out / (3 if detune else 1)


def square(freq, seconds):
    x = t(seconds)
    return sum(np.sin(2 * np.pi * freq * k * x) / k for k in range(1, int(min(15, 8000 / freq)) + 1, 2))


class Track:
    def __init__(self, seconds):
        self.buf = np.zeros((int(SR * (seconds + 4)), 2))
        self.length = int(SR * seconds)

    def add(self, start, sig, gain=1.0, pan=0.0):
        i = int(start * SR)
        n = min(len(sig), len(self.buf) - i)
        l, r = np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)
        self.buf[i:i + n, 0] += sig[:n] * gain * l * 1.41
        self.buf[i:i + n, 1] += sig[:n] * gain * r * 1.41


# D minor: i - VI - VII - v  (Dm, Bb, C, Am)
CHORDS = [(50, (62, 65, 69)), (46, (58, 62, 65)), (48, (60, 64, 67)), (45, (57, 60, 64))]


def kick():
    x = t(.35)
    f = 45 + 80 * np.exp(-x * 30)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-x * 9) + high(rng.standard_normal(len(x)), 3000) * np.exp(-x * 200) * .2


def snare():
    x = t(.25)
    return band(rng.standard_normal(len(x)), 900, 7000) * np.exp(-x * 18) * .8 + np.sin(2 * np.pi * 190 * x) * np.exp(-x * 25) * .5


def hat(open_=False):
    x = t(.18 if open_ else .05)
    return high(rng.standard_normal(len(x)), 7000) * np.exp(-x * (18 if open_ else 80)) * .5


def tom(f):
    x = t(.3)
    return np.sin(2 * np.pi * np.cumsum(f * (1 + .5 * np.exp(-x * 20))) / SR) * np.exp(-x * 10)


def bass_note(midi, seconds):
    s = saw(hz(midi), seconds) + .5 * np.sin(2 * np.pi * hz(midi) / 2 * t(seconds))
    return low(s, 500) * env(seconds, .003, .08, .5, .03)


def pad(notes, seconds):
    s = sum(saw(hz(n), seconds, .004) for n in notes)
    return low(s, 1400) * env(seconds, .4, .5, .8, .6) * .25


def pluck(midi, seconds=.25):
    x = t(seconds)
    s = saw(hz(midi), seconds)
    cutoff_env = np.exp(-x * 14)
    return (low(s, 3500) * cutoff_env + low(s, 900) * (1 - cutoff_env) * .3) * np.exp(-x * 8)


def lead(midi, seconds):
    x = t(seconds)
    vib = 1 + .006 * np.sin(2 * np.pi * 5.5 * x) * np.minimum(1, x / .3)
    f = hz(midi) * vib
    s = sum(np.sin(2 * np.pi * np.cumsum(f * k) / SR) / k for k in range(1, 12, 2)) + .4 * np.sin(2 * np.pi * np.cumsum(f * 2) / SR)
    return low(s, 2600) * env(seconds, .02, .15, .7, .12)


# Lead motif over 4 bars (beats, midi, length in beats)
MOTIF = [(0, 74, 1.5), (1.5, 77, .5), (2, 76, 1), (3, 74, 1),
         (4, 70, 1.5), (5.5, 72, .5), (6, 74, 2),
         (8, 72, 1), (9, 76, 1), (10, 79, 1.5), (11.5, 77, .5),
         (12, 76, 2), (14, 73, 1), (15, 76, 1)]


def compose():
    total = BARS * BAR
    tr = Track(total)
    K, S = kick(), snare()
    for bar in range(BARS):
        b0 = bar * BAR
        bass_root, chord = CHORDS[bar % 4]
        section = bar // 8  # 0 intro, 1 drums + lead, 2 full
        last_bar_of_section = bar % 8 == 7
        # Bass: eighth-note pulse, octave jump on the off-beats in later sections.
        for i in range(8):
            note = bass_root + (12 if section and i % 2 else 0)
            tr.add(b0 + i * BEAT / 2, bass_note(note, BEAT / 2 * .9), .55 if section else .45)
        tr.add(b0, pad(chord, BAR + .3), .9 if section < 2 else 1.0)
        # Hats from the start, quietly; drums from section 1.
        for i in range(8):
            tr.add(b0 + i * BEAT / 2, hat(open_=(i % 4 == 3 and section > 0)), .25 if section == 0 else .35, .3)
        if section == 0:
            if bar % 2 == 1: tr.add(b0 + 3 * BEAT, tom(110), .35)
        else:
            for beat in range(4):
                tr.add(b0 + beat * BEAT, K, .9)
            if section == 2: tr.add(b0 + 3.5 * BEAT, K, .6)
            tr.add(b0 + BEAT, S, .55, -.1); tr.add(b0 + 3 * BEAT, S, .55, -.1)
        if last_bar_of_section:
            # A short tom fill into the next section (and back into the loop's start).
            for k, f in enumerate((140, 120, 100, 85)):
                tr.add(b0 + 3 * BEAT + k * BEAT / 4, tom(f), .5, -.3 + k * .2)
        # Arpeggio: sixteenths over the chord in the last section, eighths in the middle one.
        if section >= 1:
            step = BEAT / (4 if section == 2 else 2)
            tones = list(chord) + [chord[0] + 12]
            for i in range(int(BAR / step)):
                tr.add(b0 + i * step, pluck(tones[i % len(tones)] + 12), .16 if section == 2 else .12, .45 if i % 2 else -.45)
        # Lead motif in section 1 (once) and section 2 (an octave up for the second half).
        if section >= 1:
            beat0 = (bar % 4) * 4
            for b, m, length in MOTIF:
                if beat0 <= b < beat0 + 4:
                    up = 12 if section == 2 and bar % 8 >= 4 else 0
                    tr.add(b0 + (b - beat0) * BEAT, lead(m + up - 12, length * BEAT), .32)
    return tr, total


def reverb(st, wet=.22):
    out = st.copy()
    for k, d in enumerate((.029, .043, .067, .089, .113, .151, .197)):
        n = int(d * SR)
        echo = np.zeros_like(st)
        echo[n:] = st[:-n]
        side = k % 2
        out[:, side] += low(echo[:, 1 - side], 4000 - k * 350) * wet * .75 ** k
    return out


def main():
    tr, total = compose()
    mix = reverb(tr.buf)
    n = tr.length
    # Wrap the tail onto the start so the loop has no gap or click.
    loop = mix[:n].copy()
    tail = mix[n:]
    loop[:len(tail)] += tail[:n]
    loop = high(loop.T, 30).T
    loop /= np.max(np.abs(loop)) / .89
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else OUT
    out.parent.mkdir(parents=True, exist_ok=True)
    data = np.ascontiguousarray(loop, dtype=np.float32)
    # libsndfile's Vorbis encoder overflows its stack on one big write: feed it in blocks.
    with sf.SoundFile(out, 'w', SR, 2, format='OGG', subtype='VORBIS') as f:
        for i in range(0, len(data), 4096):
            f.write(data[i:i + 4096])
    print(f'{out}: {n / SR:.1f}s')


if __name__ == '__main__':
    main()
