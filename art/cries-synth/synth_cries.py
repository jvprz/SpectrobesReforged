"""Synthesize original Spectrobe cries from scratch: harmonic source + formant envelope + shaped noise.
No sample of any reference recording is used; only broad traits (length, pitch arch, roughness) guide the design."""
import sys
from pathlib import Path

import numpy as np
import soundfile as sf

RATE = 44100
OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(7)


def curve(points, n):
    """Smooth contour through (position 0..1, value) points (cosine interpolation)."""
    t = np.linspace(0, 1, n)
    xs, ys = zip(*points)
    out = np.empty(n)
    for i, ti in enumerate(t):
        j = max(0, min(len(xs) - 2, np.searchsorted(xs, ti) - 1))
        a, b = xs[j], xs[j + 1]
        u = 0 if b == a else (ti - a) / (b - a)
        u = (1 - np.cos(np.pi * min(max(u, 0), 1))) / 2
        out[i] = ys[j] + (ys[j + 1] - ys[j]) * u
    return out


def formant_gain(freqs, formants):
    g = np.zeros_like(freqs)
    for centre, width, amp in formants:
        g += amp * np.exp(-0.5 * ((freqs - centre) / width) ** 2)
    return g + 0.02


def voice(duration, f0_points, env_points, formants, harmonics=40, vibrato=(6.0, 0.012), rough=(0.0, 0.0),
          breath=0.08, breath_band=(1500, 6000), tilt=1.0, sub=0.0, seed=0):
    n = int(duration * RATE)
    t = np.arange(n) / RATE
    r = np.random.default_rng(seed)
    f0 = curve(f0_points, n)
    vib_rate, vib_depth = vibrato
    f0 = f0 * (1 + vib_depth * np.sin(2 * np.pi * vib_rate * t + r.uniform(0, 6)))
    jitter = np.convolve(r.normal(0, 1, n), np.ones(400) / 400, 'same') * 0.01
    f0 = f0 * (1 + jitter)
    phase = 2 * np.pi * np.cumsum(f0) / RATE
    sig = np.zeros(n)
    for k in range(1, harmonics + 1):
        fk = f0 * k
        mask = fk < RATE / 2 - 1000
        amp = formant_gain(fk, formants) / k ** tilt
        sig += np.where(mask, amp * np.sin(k * phase + r.uniform(0, 6)), 0)
    if sub:
        sig += sub * np.sin(0.5 * phase)
    rate, depth = rough
    if depth:
        am = 1 - depth * (0.5 + 0.5 * np.sin(2 * np.pi * rate * t + 0.3 * np.sin(2 * np.pi * 3 * t)))
        sig *= am
    # breath / grit: noise band-passed in the frequency domain, following the envelope
    noise = r.normal(0, 1, n)
    spec = np.fft.rfft(noise)
    fr = np.fft.rfftfreq(n, 1 / RATE)
    lo, hi = breath_band
    spec *= np.exp(-0.5 * ((fr - (lo + hi) / 2) / ((hi - lo) / 2)) ** 2)
    noise = np.fft.irfft(spec, n)
    noise /= np.abs(noise).max() + 1e-9
    sig = sig / (np.abs(sig).max() + 1e-9) + breath * noise
    env = curve(env_points, n)
    sig *= env
    fade = int(0.004 * RATE)
    sig[:fade] *= np.linspace(0, 1, fade)
    sig[-fade:] *= np.linspace(1, 0, fade)
    return sig


def finish(sig, target_rms):
    sig = sig - sig.mean()
    sig *= target_rms / (np.sqrt((sig ** 2).mean()) + 1e-9)
    peak = np.abs(sig).max()
    if peak > 0.89:
        sig *= 0.89 / peak
    return sig.astype(np.float32)


def write(name, sig):
    sf.write(OUT / (name + '.ogg'), sig, RATE, format='OGG', subtype='VORBIS')
    sf.write(OUT / (name + '.wav'), sig, RATE, subtype='PCM_16')


# ---- Komainu: bright, eager rising-falling yelp (Corona) ----
def komainu(v, pitch=1.0, length=1.0, peak_at=0.55, seed=0):
    d = 0.70 * length
    f0 = [(0, 330 * pitch), (0.18, 420 * pitch), (peak_at, 790 * pitch), (0.8, 380 * pitch), (1, 270 * pitch)]
    env = [(0, 0.0), (0.08, 0.45), (0.35, 0.8), (peak_at, 1.0), (0.8, 0.7), (0.93, 0.3), (1, 0.0)]
    formants = [(900, 320, 1.0), (1900, 420, 0.7), (3100, 600, 0.35), (4400, 800, 0.12)]
    return voice(d, f0, env, formants, harmonics=24, vibrato=(7.5, 0.018), breath=0.10, breath_band=(2500, 7000),
                 tilt=0.7, seed=seed)


# ---- Spiko: low, gritty, rolling growl (Aurora) ----
def spiko(v, pitch=1.0, length=1.0, peak_at=0.5, seed=0):
    d = 0.56 * length
    f0 = [(0, 78 * pitch), (0.25, 108 * pitch), (peak_at, 128 * pitch), (0.8, 110 * pitch), (1, 84 * pitch)]
    env = [(0, 0.0), (0.1, 0.55), (0.28, 0.95), (0.7, 0.9), (0.9, 0.6), (1, 0.0)]
    formants = [(380, 180, 1.0), (900, 260, 0.6), (2300, 500, 0.25), (3600, 700, 0.1)]
    return voice(d, f0, env, formants, harmonics=60, vibrato=(5.0, 0.01), rough=(46, 0.55), breath=0.12,
                 breath_band=(1500, 4500), tilt=0.55, sub=0.25, seed=seed)


ref_rms = {'komainu': float(sys.argv[2]), 'spiko': float(sys.argv[3])}
variants = [dict(), dict(pitch=1.06, length=0.94, peak_at=0.5, seed=1), dict(pitch=0.95, length=1.07, peak_at=0.6, seed=2)]
for name, fn in [('komainu', komainu), ('spiko', spiko)]:
    for i, kw in enumerate(variants, start=1):
        write(f'{name}_cry_{i}', finish(fn(None, **kw), ref_rms[name]))
print('done')
