"""Synthesizes the excavation field tools' sounds from scratch (no samples): python synth_tools.py <out_dir>.

Each tool gets a sound that matches what it does: an electric drill motor, a pneumatic piton strike, an air
blower, a ratchet repair, a gas burner, a water spray, a suction vacuum, the Giga tool's energy chime and the
remote blast charge beeps.
"""
import sys
import pathlib
import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfilt

SR = 44100
rng = np.random.default_rng(20261223)


def t(seconds):
    return np.arange(int(SR * seconds)) / SR


def band(x, lo, hi, order=4):
    return sosfilt(butter(order, [lo, hi], btype='band', fs=SR, output='sos'), x)


def low(x, f, order=4):
    return sosfilt(butter(order, f, btype='low', fs=SR, output='sos'), x)


def high(x, f, order=4):
    return sosfilt(butter(order, f, btype='high', fs=SR, output='sos'), x)


def env(n, attack=.01, release=.05):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    if a: e[:a] = np.linspace(0, 1, a)
    if r: e[-r:] *= np.linspace(1, 0, r)
    return e


def norm(x, peak=.8):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def noise(n):
    return rng.standard_normal(n)


def drill():
    # Motor whine with rotation ripple, plus grinding grit; seamless enough to repeat every half second.
    x = t(.5)
    f = 180 + 6 * np.sin(2 * np.pi * 7 * x)
    phase = 2 * np.pi * np.cumsum(f) / SR
    motor = .5 * np.sign(np.sin(phase)) * .3 + .4 * np.sin(phase) + .25 * np.sin(2 * phase) + .15 * np.sin(3.02 * phase)
    motor = low(motor, 2500)
    grit = band(noise(len(x)), 1500, 5000) * (.6 + .4 * np.abs(np.sin(2 * np.pi * 23 * x)))
    return norm((motor * .7 + grit * .35) * env(len(x), .02, .02), .7)


def piton():
    # Pneumatic thump: low body, a click of metal and a stony crunch.
    x = t(.35)
    body = np.sin(2 * np.pi * (90 * np.exp(-x * 9)) * x) * np.exp(-x * 14)
    click = high(noise(len(x)), 3000) * np.exp(-x * 80) * .5
    crunch = band(noise(len(x)), 300, 2500) * np.exp(-x * 18) * .6
    return norm(body + click + crunch, .85)


def blower():
    # A breathy gust: noise swept through a moving band, swelling and fading.
    x = t(.6)
    n = noise(len(x))
    out = np.zeros(len(x))
    for i in range(12):
        lo, hi = 300 + i * 60, 1400 + i * 160
        seg = slice(i * len(x) // 12, (i + 1) * len(x) // 12)
        out[seg] = band(n, lo, hi)[seg]
    swell = np.sin(np.pi * x / x[-1]) ** 1.5
    return norm(out * swell, .65)


def recovery():
    # Three ratchet clicks, then a bright metallic ping.
    x = t(.7)
    out = np.zeros(len(x))
    for k, start in enumerate((.0, .09, .18)):
        i = int(start * SR)
        c = high(noise(int(.03 * SR)), 2500) * np.exp(-np.arange(int(.03 * SR)) / SR * 140)
        out[i:i + len(c)] += c * (.7 - .1 * k)
    i = int(.3 * SR)
    y = x[:len(x) - i]
    ping = sum(a * np.sin(2 * np.pi * f * y) for f, a in ((1760, .6), (2640, .3), (4180, .15))) * np.exp(-y * 7)
    out[i:] += ping
    return norm(out, .7)


def fire():
    # A gas burner: steady roar with a crackly hiss.
    x = t(.6)
    roar = low(noise(len(x)), 500) * 1.4
    hiss = band(noise(len(x)), 2500, 7000) * .5
    crackle = np.zeros(len(x))
    for _ in range(14):
        i = rng.integers(0, len(x) - 400)
        crackle[i:i + 400] += high(noise(400), 3000) * np.exp(-np.arange(400) / 60)
    return norm((roar + hiss + crackle * .6) * env(len(x), .05, .15), .7)


def water():
    # A pressure spray: bright noise with droplets.
    x = t(.55)
    spray = band(noise(len(x)), 1800, 9000) * (.8 + .2 * np.sin(2 * np.pi * 13 * x))
    drops = np.zeros(len(x))
    for _ in range(18):
        i = rng.integers(0, len(x) - 900)
        y = np.arange(900) / SR
        drops[i:i + 900] += np.sin(2 * np.pi * rng.uniform(900, 2200) * y * (1 + y * 8)) * np.exp(-y * 60)
    return norm((spray + drops * .5) * env(len(x), .03, .15), .65)


def vacuum():
    # Suction: a rising motor whine under rushing air.
    x = t(.8)
    f = 220 + 260 * (x / x[-1]) ** .6
    phase = 2 * np.pi * np.cumsum(f) / SR
    motor = .5 * np.sin(phase) + .25 * np.sin(2 * phase) + .12 * np.sin(4 * phase)
    air = band(noise(len(x)), 400, 3000) * (.4 + .6 * x / x[-1])
    return norm((motor * .6 + air * .5) * env(len(x), .08, .1), .7)


def giga():
    # An energy charge sweeping up, then a crystalline chord.
    x = t(.9)
    sweep = np.sin(2 * np.pi * np.cumsum(300 + 900 * (x / .45) ** 2) / SR) * (x < .45) * np.exp(-((x - .45) ** 2) * 0)
    sweep *= np.linspace(.2, 1, len(x))
    y = np.clip(x - .45, 0, None)
    chord = sum(a * np.sin(2 * np.pi * f * y) for f, a in ((1046, .5), (1318, .4), (1568, .35), (2093, .2))) * np.exp(-y * 5) * (x >= .45)
    return norm(sweep * .4 + chord, .7)


def beep(times, freq):
    x = t(.12 * times + .1)
    out = np.zeros(len(x))
    for k in range(times):
        i = int(k * .12 * SR)
        y = np.arange(int(.07 * SR)) / SR
        out[i:i + len(y)] += np.sign(np.sin(2 * np.pi * freq * y)) * .4 * env(len(y), .002, .01)
    return norm(low(out, 6000), .55)


SOUNDS = {
    'drill': drill, 'piton': piton, 'blower': blower, 'recovery': recovery, 'fire': fire, 'water': water,
    'vacuum': vacuum, 'giga': giga,
    'blast_arm': lambda: beep(2, 1400), 'blast_trigger': lambda: beep(3, 2000),
}

if __name__ == '__main__':
    out = pathlib.Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    for name, make in SOUNDS.items():
        sf.write(out / f'{name}.ogg', make().astype(np.float32), SR, format='OGG', subtype='VORBIS')
        print(name)
