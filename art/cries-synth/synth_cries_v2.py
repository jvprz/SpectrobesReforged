"""Spectrobe cries, version 2: a vocal source-filter model built from scratch.

Source: a glottal pulse train (Rosenberg pulses) with natural period jitter and amplitude shimmer.
Filter: time-varying formant resonators (a moving "mouth") plus a gentle low-pass.
Space: a very short, quiet room response so the voice is not bone dry.
No reference recording is read or reused; only broad traits (length, pitch arch, growl) guide each design.

Usage: python synth_cries_v2.py <output folder>
"""
import sys
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import butter, lfilter, sosfilt

RATE = 44100
BLOCK = 64


def curve(points, n):
    t = np.linspace(0, 1, n)
    xs, ys = zip(*points)
    out = np.empty(n)
    for i, ti in enumerate(t):
        j = max(0, min(len(xs) - 2, np.searchsorted(xs, ti) - 1))
        a, b = xs[j], xs[j + 1]
        u = 0 if b == a else min(max((ti - a) / (b - a), 0), 1)
        u = (1 - np.cos(np.pi * u)) / 2
        out[i] = ys[j] + (ys[j + 1] - ys[j]) * u
    return out


def glottal_source(f0, rng, jitter=0.012, shimmer=0.06, open_q=0.6, speed=2.2, fry=0.0):
    """Pulse train: one Rosenberg pulse per period; fry alternates pulse strength (period doubling, growl)."""
    n = len(f0)
    out = np.zeros(n)
    pos = 0.0
    k = 0
    while pos < n - 1:
        i = int(pos)
        period = RATE / max(f0[i], 30) * (1 + rng.normal(0, jitter))
        open_len = max(int(period * open_q), 4)
        tp = open_len * speed / (1 + speed)
        tn = open_len - tp
        t = np.arange(open_len)
        pulse = np.where(t < tp, 0.5 * (1 - np.cos(np.pi * t / tp)), np.cos(np.pi * (t - tp) / (2 * tn)))
        amp = 1 + rng.normal(0, shimmer)
        if fry:
            amp *= 1 - fry if k % 2 else 1
        end = min(i + open_len, n)
        out[i:end] += amp * pulse[: end - i]
        pos += period
        k += 1
    d = np.diff(out, prepend=0.0)  # glottal flow derivative: the excitation the vocal tract hears
    return d / (np.abs(d).max() + 1e-9)


def resonator_coeffs(freq, bw):
    r = np.exp(-np.pi * bw / RATE)
    theta = 2 * np.pi * freq / RATE
    a = [1.0, -2 * r * np.cos(theta), r * r]
    b = [1 - r]  # keep gain roughly flat across frequency
    return b, a


def formant_filter(x, tracks):
    """tracks: list of (freq_curve, bandwidth, gain) applied in parallel, updated every BLOCK samples."""
    y = np.zeros_like(x)
    for freqs, bw, gain in tracks:
        zi = np.zeros(2)
        part = np.zeros_like(x)
        for s in range(0, len(x), BLOCK):
            b, a = resonator_coeffs(freqs[min(s + BLOCK // 2, len(x) - 1)], bw)
            seg, zi = lfilter(b, a, x[s:s + BLOCK], zi=zi * 1.0 if zi.shape == (2,) else np.zeros(2))
            part[s:s + BLOCK] = seg
        y += gain * part
    return y


def room(x, rng, length=0.09, mix=0.12):
    n = int(length * RATE)
    ir = rng.normal(0, 1, n) * np.exp(-np.linspace(0, 7, n))
    ir = sosfilt(butter(2, 3500, 'low', fs=RATE, output='sos'), ir)
    ir /= np.abs(ir).sum()
    wet = np.convolve(x, ir)[: len(x)]
    return (1 - mix) * x + mix * wet / (np.abs(wet).max() + 1e-9) * np.abs(x).max()


def render(duration, f0_pts, env_pts, formant_pts, seed, jitter=0.012, shimmer=0.06, fry=0.0, aspiration=0.015,
           lowpass=6500, vibrato=(6.5, 0.012), open_q=0.6):
    rng = np.random.default_rng(seed)
    n = int(duration * RATE)
    t = np.arange(n) / RATE
    f0 = curve(f0_pts, n)
    drift = np.convolve(rng.normal(0, 1, n), np.ones(2000) / 2000, 'same') * 0.15
    f0 *= (1 + vibrato[1] * np.sin(2 * np.pi * vibrato[0] * t + rng.uniform(0, 6))) * (1 + 0.02 * drift)
    src = glottal_source(f0, rng, jitter=jitter, shimmer=shimmer, fry=fry, open_q=open_q)
    # breath only where the voice is, very low, pulsed with the voice amplitude
    breath = rng.normal(0, 1, n) * aspiration
    breath = sosfilt(butter(2, [1800, 5500], 'band', fs=RATE, output='sos'), breath)
    tracks = [(curve(p, n), bw, g) for p, bw, g in formant_pts]
    voice = formant_filter(src + breath, tracks)
    voice = sosfilt(butter(4, lowpass, 'low', fs=RATE, output='sos'), voice)
    voice = sosfilt(butter(2, 70, 'high', fs=RATE, output='sos'), voice)
    env = curve(env_pts, n)
    voice *= env
    fade = int(0.005 * RATE)
    voice[:fade] *= np.linspace(0, 1, fade)
    voice[-fade:] *= np.linspace(1, 0, fade)
    voice = room(voice, rng)
    return voice


def finish(x, peak=0.85):
    x = x - x.mean()
    return (x / (np.abs(x).max() + 1e-9) * peak).astype(np.float32)


def komainu(pitch=1.0, length=1.0, peak_at=0.5, seed=0):
    """Bright, eager yip that rises and falls: open 'ya-ow' mouth."""
    d = 0.62 * length
    f0 = [(0, 360 * pitch), (0.12, 470 * pitch), (peak_at, 760 * pitch), (0.78, 430 * pitch), (1, 300 * pitch)]
    env = [(0, 0), (0.06, 0.6), (0.3, 0.9), (peak_at, 1.0), (0.78, 0.65), (0.92, 0.25), (1, 0)]
    formants = [
        ([(0, 650), (peak_at, 950), (1, 600)], 120, 1.0),
        ([(0, 1700), (peak_at, 1500), (1, 1000)], 160, 0.75),
        ([(0, 2700), (1, 2500)], 220, 0.5),
        ([(0, 3600), (1, 3500)], 300, 0.12),
    ]
    return render(d, f0, env, formants, seed, jitter=0.008, shimmer=0.05, aspiration=0.01, lowpass=8500,
                  vibrato=(7.0, 0.015), open_q=0.55)


def spiko(pitch=1.0, length=1.0, peak_at=0.5, seed=0):
    """Low rolling growl with a closed 'grr-oo' mouth; period doubling gives the rasp instead of noise."""
    d = 0.56 * length
    f0 = [(0, 84 * pitch), (0.25, 108 * pitch), (peak_at, 124 * pitch), (0.8, 108 * pitch), (1, 88 * pitch)]
    env = [(0, 0), (0.1, 0.6), (0.3, 1.0), (0.75, 0.9), (0.92, 0.45), (1, 0)]
    formants = [
        ([(0, 420), (peak_at, 520), (1, 400)], 90, 1.0),
        ([(0, 850), (peak_at, 950), (1, 780)], 120, 0.6),
        ([(0, 2200), (1, 2100)], 200, 0.4),
        ([(0, 3100), (1, 3000)], 260, 0.08),
    ]
    return render(d, f0, env, formants, seed, jitter=0.035, shimmer=0.14, fry=0.45, aspiration=0.008,
                  lowpass=5500, vibrato=(4.5, 0.01), open_q=0.7)


if __name__ == '__main__':
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    takes = [dict(seed=1), dict(pitch=1.07, length=0.92, peak_at=0.45, seed=2), dict(pitch=0.94, length=1.08, peak_at=0.58, seed=3)]
    for name, fn in [('komainu', komainu), ('spiko', spiko)]:
        for i, kw in enumerate(takes, start=1):
            x = finish(fn(**kw))
            sf.write(out / f'{name}_cry_v2_{i}.wav', x, RATE, subtype='PCM_16')
            sf.write(out / f'{name}_cry_v2_{i}.ogg', x, RATE, format='OGG', subtype='VORBIS')
    print('done')
