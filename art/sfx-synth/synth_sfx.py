"""Synthesizes the mod's remaining sound effects from scratch (no samples, no recordings).

Covers everything that still used a vanilla stand-in or had no sound: the excavation table (digging,
layer breaks, cracks, the shattered specimen, repairs, blasts, warnings and the completion fanfares),
minerals and training, Spectrobe hurt/death, the vortex deflecting arrows, the Prizmod and the
excavator villager's workstation.

Usage (from the repository root):
    python art/sfx-synth/synth_sfx.py
Writes OGG files into src/main/resources/assets/spectrobesreforged/sounds/sfx/, a manifest
(art/sfx-synth/manifest.json) and art/sfx-synth/preview.html, a local page to listen to every sound
(open it straight from disk; it is never packaged with the mod). Deterministic: same seed, same files.
"""
import base64
import json
import sys
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfilt

SR = 44100
ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'src/main/resources/assets/spectrobesreforged/sounds/sfx'
MANIFEST = Path(__file__).with_name('manifest.json')
PREVIEW_TEMPLATE = Path(__file__).with_name('preview.template.html')
PREVIEW = Path(__file__).with_name('preview.html')
rng = np.random.default_rng(20261226)


# ------------------------------------------------------------------ building blocks

def t(seconds):
    return np.arange(int(SR * seconds)) / SR


def noise(n):
    return rng.standard_normal(n)


def band(x, lo, hi, order=3):
    return sosfilt(butter(order, [lo, hi], btype='band', fs=SR, output='sos'), x)


def low(x, f, order=3):
    return sosfilt(butter(order, f, btype='low', fs=SR, output='sos'), x)


def high(x, f, order=3):
    return sosfilt(butter(order, f, btype='high', fs=SR, output='sos'), x)


def decay(x, rate):
    return np.exp(-x * rate)


def fade(sig, attack=.004, release=.02):
    n = len(sig)
    e = np.ones(n)
    a, r = min(n, int(attack * SR)), min(n, int(release * SR))
    if a: e[:a] = np.linspace(0, 1, a)
    if r: e[-r:] *= np.linspace(1, 0, r)
    return sig * e


def tone(freq, seconds, rate=6.0, partials=((1, 1.0),), phase_noise=0.0):
    x = t(seconds)
    f = np.full_like(x, freq) if np.isscalar(freq) else freq
    phase = 2 * np.pi * np.cumsum(f) / SR
    out = sum(a * np.sin(k * phase) for k, a in partials)
    if phase_noise:
        out = out * (1 + phase_noise * low(noise(len(x)), 30))
    return out * decay(x, rate)


def bell(freq, seconds, rate=5.0):
    # Inharmonic partials of a small glass/metal bell.
    return tone(freq, seconds, rate, ((1, 1.0), (2.76, .45), (5.4, .2), (8.93, .08)))


def place(total, *parts):
    """Mix (offset_seconds, signal, gain) parts into a buffer of `total` seconds."""
    out = np.zeros(int(SR * total))
    for offset, sig, gain in parts:
        i = int(offset * SR)
        n = min(len(sig), len(out) - i)
        if n > 0:
            out[i:i + n] += sig[:n] * gain
    return out


def norm(x, peak=.8):
    return fade(x / (np.max(np.abs(x)) + 1e-9) * peak)


def reverb(x, size=.25, wet=.25):
    """A cheap room: a few decaying, filtered echoes."""
    out = x.copy()
    for k, delay in enumerate((.031, .047, .071, .103, .149)):
        d = int(delay * SR * (size / .25))
        echo = np.zeros_like(x)
        echo[d:] = x[:-d] if d else x
        out += low(echo, 3500 - k * 400) * wet * (.7 ** k)
    return out


# ------------------------------------------------------------------ excavation table

def dig_soil():
    # Brushing loose earth: a short grainy scrape with a soft thud.
    x = t(.22)
    grit = band(noise(len(x)), 500, 3200) * decay(x, 16)
    grit *= .6 + .4 * np.abs(np.sin(2 * np.pi * 31 * x))
    thud = low(noise(len(x)), 220) * decay(x, 30) * 2
    return norm(grit + thud, .55)


def dig_rock():
    # A pick biting stone: bright tick, gritty crunch and a little ring.
    x = t(.26)
    tick = high(noise(len(x)), 3500) * decay(x, 120)
    crunch = band(noise(len(x)), 900, 4200) * decay(x, 22)
    ring = tone(2300, .26, 28, ((1, 1), (1.53, .4))) * .25
    return norm(tick * .8 + crunch + ring, .6)


def layer_break():
    # The overburden gives way: a deep crack, then rubble sliding off.
    x = t(1.0)
    crack = band(noise(len(x)), 150, 2500) * decay(x, 14)
    boom = tone(65 * np.exp(-t(1.0) * 1.5), 1.0, 5, ((1, 1), (2, .3)))
    rubble = np.zeros(len(x))
    for k in range(14):
        start = .12 + k * .045 + rng.random() * .03
        chunk = band(noise(int(SR * .09)), 300 + rng.random() * 900, 2500 + rng.random() * 2000) * decay(t(.09), 35)
        rubble = rubble + place(1.0, (start, chunk, .55 * (1 - k / 16)))
    return norm(reverb(crack + boom * .9 + rubble, .3, .2), .85)


def crack():
    # Warning that the specimen took damage: a dry, high fracture with a tense ring.
    x = t(.45)
    snap = high(noise(len(x)), 2000) * decay(x, 70)
    fracture = band(noise(len(x)), 1200, 6000) * decay(x, 18) * (np.sin(2 * np.pi * 47 * x) > 0)
    ring = tone(1650, .45, 9, ((1, 1), (2.31, .35))) * .3
    return norm(snap + fracture * .6 + ring, .7)


def shatter():
    # The specimen breaks: a burst of fragments raining down, ending on a hollow low note.
    x = t(1.4)
    burst = high(noise(len(x)), 1500) * decay(x, 22)
    shards = np.zeros(len(x))
    for k in range(26):
        start = rng.random() * .7
        f = 1800 + rng.random() * 4200
        shards = shards + place(1.4, (start, bell(f, .25, 26), .25 * (1 - start)))
    sad = tone(np.linspace(220, 165, len(x)), 1.4, 2.4, ((1, 1), (2, .2)))
    return norm(reverb(burst * .7 + shards + sad * .45, .35, .3), .8)


def repair():
    # The Recovery tool knits the specimen back together: a rising sparkle of bells.
    notes = (784, 988, 1175, 1568)
    parts = [(i * .07, bell(f, .6, 7), .5) for i, f in enumerate(notes)]
    shimmer = band(noise(int(SR * .5)), 5000, 9000) * decay(t(.5), 6) * .15
    return norm(reverb(place(.9, *parts, (0, shimmer, 1)), .3, .3), .6)


def blast():
    # A contained charge on the board: thump, crackle and settling dust (smaller than a TNT blast).
    x = t(1.1)
    thump = tone(55 * np.exp(-t(1.1) * 3), 1.1, 6, ((1, 1), (2, .4))) * 1.4
    body = low(noise(len(x)), 900) * decay(x, 7)
    crackle = low(high(noise(len(x)), 2500) * (rng.random(len(x)) > .985), 7000) * decay(x, 9) * 1.5
    return norm(reverb(thump + body + crackle, .4, .25), .85)


def warning():
    # Stress, heat or gas is getting dangerous: two short, soft beeps a fourth apart.
    beep = lambda f: fade(np.sin(2 * np.pi * f * t(.09)) * .8 + np.sin(4 * np.pi * f * t(.09)) * .15, .005, .03)
    return norm(place(.32, (0, beep(1320), 1), (.14, beep(1760), 1)), .45)


def complete():
    # Clean extraction: a bright four-note arpeggio over a warm pad.
    notes = (523, 659, 784, 1047)
    parts = [(i * .11, tone(f, 1.1, 3.5, ((1, 1), (2, .25), (3, .1))), .55) for i, f in enumerate(notes)]
    pad = tone(261.6, 1.5, 1.6, ((1, 1), (1.5, .5), (2, .3))) * .35
    return norm(reverb(place(1.6, *parts, (0, pad, 1)), .4, .35), .75)


def perfect():
    # A flawless dig (medal): the fanfare climbs one step further and ends on a sparkling chord.
    notes = (523, 659, 784, 1047, 1319)
    parts = [(i * .095, tone(f, 1.2, 3.2, ((1, 1), (2, .3), (3, .12))), .55) for i, f in enumerate(notes)]
    chord = sum(bell(f, 1.4, 3) for f in (1568, 1976, 2349)) * .25
    sparkle = band(noise(int(SR * 1.2)), 6000, 10000) * decay(t(1.2), 4) * .12
    return norm(reverb(place(2.0, *parts, (.5, chord, 1), (.5, sparkle, 1)), .45, .4), .8)


# ------------------------------------------------------------------ minerals and training

def mineral_feed():
    # A companion crunches a mineral: two crisp bites and a tiny chime.
    bite = lambda: band(noise(int(SR * .08)), 1500, 6000) * decay(t(.08), 45)
    return norm(place(.5, (0, bite(), 1), (.12, bite(), .8), (.22, bell(1760, .28, 12), .35)), .6)


def mineral_chroma():
    # A Chroma mineral recolors a companion: a shimmering sweep upward.
    x = t(.9)
    sweep = np.sin(2 * np.pi * np.cumsum(500 + 1500 * (x / x[-1]) ** 2) / SR)
    vib = 1 + .3 * np.sin(2 * np.pi * 9 * x)
    glitter = band(noise(len(x)), 4000, 9000) * (.4 + .6 * (x / x[-1])) * .25
    return norm(reverb((sweep * .5 * vib + glitter) * np.sin(np.pi * x / x[-1]), .35, .3), .55)


def stat_up():
    # A stat rises after training: a quick upward three-note sting.
    parts = [(i * .07, tone(f, .45, 7, ((1, 1), (2, .3))), .6) for i, f in enumerate((880, 1109, 1319))]
    return norm(reverb(place(.7, *parts), .25, .25), .6)


# ------------------------------------------------------------------ creatures

def vortex_deflect():
    # An arrow glances off the vortex: a whooshing, resonant ping.
    x = t(.5)
    ping = tone(np.linspace(1400, 900, len(x)), .5, 8, ((1, 1), (1.5, .3))) * .6
    whoosh = band(noise(len(x)), 300, 1800) * decay(x, 6) * np.sin(np.pi * x / x[-1])
    return norm(reverb(ping + whoosh * .7, .3, .3), .7)


# ------------------------------------------------------------------ Prizmod and villager

def swirl(seconds, f0, f1, rate_hz=3.0):
    """Wind spinning around: band noise whose centre sweeps from f0 to f1 and pulses as it turns."""
    x = t(seconds)
    raw = noise(len(x))
    lo, hi = band(raw, 150, 900), band(raw, 900, 4000)
    mix = np.linspace(0, 1, len(x)) if f1 > f0 else np.linspace(1, 0, len(x))
    spin = .55 + .45 * np.sin(2 * np.pi * rate_hz * x + 3 * x * x)
    return (lo * (1 - mix) + hi * mix * .7) * spin


def vortex_appear():
    # A rift tears open: rising swirl, a low thump and a dissonant shimmer settling.
    x = t(1.6)
    rise = swirl(1.6, 200, 3000, 4) * np.minimum(1, x / 1.1) * decay(np.maximum(0, x - 1.1), 6)
    thump = place(1.6, (1.05, low(noise(int(SR * .4)), 160) * decay(t(.4), 9) * 3, 1))
    shimmer = place(1.6, (1.05, tone(311, .55, 4, ((1, 1), (1.5, .4), (2.03, .3))), .35))
    return norm(reverb(rise * .8 + thump + shimmer, .4, .3), .7)


def vortex_hum():
    # The idle vortex: a slow turning drone with breathy wind. Played every 5 s, so it overlaps itself.
    seconds = 5.4
    x = t(seconds)
    beat = .6 + .4 * np.sin(2 * np.pi * .8 * x)
    drone = (np.sin(2 * np.pi * 73.4 * x) + .6 * np.sin(2 * np.pi * 110.3 * x)
             + .25 * np.sin(2 * np.pi * 146.1 * x)) * beat
    wind = swirl(seconds, 300, 300, 1.2) * .9
    out = drone * .5 + wind
    e = np.minimum(1, np.minimum(x / .6, (seconds - x) / .6))
    return norm(out * e, .5)


def vortex_approach():
    # The vortex has noticed you: a low swell with a sinister two-note rise.
    x = t(1.4)
    swell = swirl(1.4, 200, 1500, 5) * np.sin(np.pi * x / 1.4) ** 2
    notes = place(1.4, (.1, tone(146.8, 1.2, 2.2, ((1, 1), (2, .35), (3, .15))), .45),
                  (.45, tone(155.6, .95, 2.4, ((1, 1), (2, .35), (3, .15))), .5))
    return norm(reverb(swell * .7 + notes, .35, .3), .65)


def vortex_raid_start():
    # You are pulled in: a fast inward rush, an impact and a tense minor stab with a ringing tail.
    x = t(2.2)
    rush = swirl(.7, 300, 4000, 9) * np.linspace(.1, 1, int(SR * .7)) ** 2
    hit = low(noise(int(SR * .6)), 120) * decay(t(.6), 6) * 3
    hit[:int(SR * .2)] += band(noise(int(SR * .2)), 800, 6000) * decay(t(.2), 25)
    chord = sum(tone(f, 1.5, 1.8, ((1, 1), (2, .5), (3, .25), (4, .12))) for f in (110, 130.8, 164.8, 220))
    ring = bell(880, 1.4, 2.5) * .5 + bell(932, 1.4, 2.8) * .35
    out = place(2.2, (0, rush, .8), (.68, hit, 1), (.68, chord, .32), (.72, ring, .35))
    return norm(reverb(out, .5, .35), .85)


def vortex_cleared():
    # Victory: the Krawl are gone. A bright rising arpeggio that resolves on a major chord.
    notes = [(0, 523.3), (.11, 659.3), (.22, 784.0), (.33, 1046.5)]
    parts = [(o, tone(f, .5, 5, ((1, 1), (2, .3), (3, .1))), .5) for o, f in notes]
    chord = sum(tone(f, 1.3, 2.4, ((1, 1), (2, .3))) for f in (523.3, 659.3, 784.0))
    sparkles = [(.45 + k * .06, bell(2093 + k * 190, .35, 10), .12) for k in range(8)]
    return norm(reverb(place(1.8, *parts, (.44, chord, .4), *sparkles), .45, .3), .8)


def vortex_failed():
    # The raid is called off: a sinking minor phrase that fades into the wind.
    phrase = place(1.6, (0, tone(220, .6, 4, ((1, 1), (2, .3))), .5),
                   (.25, tone(207.7, .6, 4, ((1, 1), (2, .3))), .5),
                   (.5, tone(164.8, 1.1, 2.6, ((1, 1), (2, .3))), .55))
    wind = swirl(1.6, 1500, 200, 2) * decay(t(1.6), 2) * .5
    return norm(reverb(phrase + wind, .4, .3), .6)


def vortex_vanish():
    # The vortex collapses: wind sucked inward, a soft implosion pop and fading glints.
    x = t(1.3)
    suck = swirl(.75, 3000, 200, 7) * np.linspace(1, .3, int(SR * .75))
    pop = low(noise(int(SR * .25)), 300) * decay(t(.25), 18) * 2.5
    glints = [(.8 + k * .07, bell(1760 + k * 220, .3, 12), .15) for k in range(5)]
    return norm(reverb(place(1.3, (0, suck, .9), (.74, pop, 1), *glints), .35, .3), .7)


def scanner_fossil():
    # A fossil marker pops up: a warm sonar ping with a soft echo.
    ping = tone(880, .7, 7, ((1, 1), (2, .25), (3, .08)))
    blip = tone(np.linspace(1320, 880, int(SR * .05)), .05, 0)
    return norm(reverb(place(.8, (0, ping, 1), (0, blip, .3), (.16, ping[:int(SR * .5)], .22)), .3, .25), .6)


def scanner_mineral():
    # A mineral marker: a brighter, glassy double chime.
    return norm(reverb(place(.6, (0, bell(1568, .5, 9), .8), (.07, bell(2093, .45, 10), .6)), .25, .25), .55)


def prizmod_open():
    # The device wakes up: a soft rising blip pair with a short digital hum.
    up = lambda f: tone(f, .16, 18, ((1, 1), (2, .2)))
    hum = band(noise(int(SR * .25)), 200, 800) * decay(t(.25), 12) * .2
    return norm(place(.35, (0, up(660), .6), (.07, up(990), .6), (0, hum, 1)), .5)


def prizmod_close():
    down = lambda f: tone(f, .16, 18, ((1, 1), (2, .2)))
    return norm(place(.3, (0, down(990), .6), (.07, down(660), .6)), .45)


def prizmod_page():
    # Turning a page of the collection: a light tick and a tiny swish.
    tick = high(noise(int(SR * .05)), 3000) * decay(t(.05), 90)
    swish = band(noise(int(SR * .12)), 1500, 5000) * decay(t(.12), 30) * .5
    return norm(place(.14, (0, tick, 1), (.01, swish, 1)), .35)


def excavator_work():
    # The excavator villager at the excavation table: two taps of a small chisel and a brush stroke.
    tap = lambda f: tone(f, .12, 40, ((1, 1), (2.4, .3))) + high(noise(int(SR * .12)), 2500) * decay(t(.12), 80) * .6
    brush = band(noise(int(SR * .25)), 800, 4000) * np.sin(np.pi * t(.25) / .25) * .35
    return norm(place(.7, (0, tap(1900), 1), (.16, tap(2100), .9), (.36, brush, 1)), .55)


# ------------------------------------------------------------------ team combat (chapter 2)

def spectrobe_swing():
    # A heavy limb cutting the air: a short low whoosh that rises.
    n = int(SR * .32)
    sweep = band(noise(n), 300, 1800) * np.sin(np.pi * t(.32) / .32) ** 2
    sweep = sweep * (0.6 + 0.4 * np.linspace(0, 1, n))
    return norm(low(sweep, 2600), .55)


def spectrobe_sweep():
    # The spinning tail: a wide whoosh with a metallic ring as it completes the circle.
    n = int(SR * .5)
    whoosh = band(noise(n), 400, 3000) * np.sin(np.pi * t(.5) / .5) ** 1.5
    ring = bell(880, .5, 7) * .25
    return norm(reverb(place(.6, (0, whoosh, 1), (.18, ring, 1)), .2, .2), .7)


def spectrobe_hit():
    # A solid blow landing on a Krawl: a thump with a crisp snap on top.
    thump = tone(110, .18, 22, ((1, 1), (2, .3))) * 1.2
    snap = high(noise(int(SR * .07)), 2500) * decay(t(.07), 70)
    return norm(place(.2, (0, thump, 1), (0, snap, .7)), .75)


def spectrobe_smash():
    # The anchor slamming into the ground: a deep boom, rumble and falling debris.
    boom = tone(60, .7, 6, ((1, 1), (1.5, .4), (2, .2))) * 1.4
    rumble = low(noise(int(SR * .8)), 220) * decay(t(.8), 4) * .8
    debris = band(noise(int(SR * .6)), 1500, 6000) * decay(t(.6), 9) * .3
    return norm(reverb(place(.9, (0, boom, 1), (0, rumble, 1), (.05, debris, 1)), .35, .25), .85)


def spectrobe_charge():
    # Energy gathering for one second: a rising, shimmering tone with crackles.
    seconds = 1.0
    x = t(seconds)
    f = 220 * 2 ** (x * 1.6)
    hum = tone(f, seconds, 0, ((1, 1), (2, .35), (3, .15))) * (x / seconds) ** .6
    crackle = band(noise(len(x)), 3000, 8000) * (np.random.default_rng(7).random(len(x)) > .985) * .8
    return norm(place(seconds, (0, hum, .7), (0, crackle, 1)), .55)


def spectrobe_charged():
    # Fully charged: a bright double chime.
    return norm(reverb(place(.8, (0, bell(1320, .7, 5), 1), (.08, bell(1980, .6, 6), .7)), .3, .3), .6)


def spectrobe_deploy():
    # A team member comes out of the Prizmod: a quick rising sparkle.
    up = lambda f: tone(f, .2, 14, ((1, 1), (2, .25)))
    shimmer = band(noise(int(SR * .35)), 2500, 7000) * decay(t(.35), 10) * .25
    return norm(place(.45, (0, up(523), .7), (.06, up(784), .7), (.12, up(1046), .7), (0, shimmer, 1)), .55)


def spectrobe_recall():
    # Back into the Prizmod: the same sparkle falling.
    down = lambda f: tone(f, .2, 14, ((1, 1), (2, .25)))
    return norm(place(.4, (0, down(1046), .6), (.06, down(784), .6), (.12, down(523), .6)), .5)


def spectrobe_part():
    # Fitting a custom part: a metal click and a short resonant ring.
    click = high(noise(int(SR * .04)), 3000) * decay(t(.04), 120)
    ring = tone(740, .5, 8, ((1, 1), (2.7, .3), (4.1, .1)))
    return norm(place(.55, (0, click, 1), (.02, ring, .6)), .6)


def spectrobe_evolve_glow():
    # The light gathers around a Spectrobe that is about to evolve: a slow swelling choir-like pad.
    seconds = 1.5
    x = t(seconds)
    pad = sum(tone(f * 2 ** (x * .4), seconds, 0, ((1, 1), (2, .2))) for f in (262, 330, 392)) * (x / seconds) ** 1.5
    sparkle = band(noise(len(x)), 4000, 9000) * (x / seconds) * .15
    return norm(reverb(place(seconds, (0, pad, .5), (0, sparkle, 1)), .4, .3), .6)


def spectrobe_evolve_flash():
    # The flash of evolution: a bright burst and a ringing major chord.
    burst = band(noise(int(SR * .3)), 1000, 9000) * decay(t(.3), 12)
    chord = sum(bell(f, 1.4, 2.5) for f in (523, 659, 784, 1046)) * .35
    return norm(reverb(place(1.5, (0, burst, .7), (0, chord, 1)), .5, .35), .8)


# ------------------------------------------------------------------ healing (chapter 2)

def sparkle(seconds, lo=4000, hi=9000, density=.992, seed=3):
    """Glittering specks of light: sparse bright dots over a faint airy band."""
    x = t(seconds)
    dots = (np.random.default_rng(seed).random(len(x)) > density).astype(float)
    return band(low(dots, 9000) + band(noise(len(x)), lo, hi) * .15, lo, hi)


def heal_pod_start():
    # The pod switches on and the light rises for three seconds: a soft swelling pad with sparkles climbing.
    seconds = 3.0
    x = t(seconds)
    swell = (x / seconds) ** 1.2
    pad = sum(tone(f * 2 ** (x * .35), seconds, 0, ((1, 1), (2, .15))) for f in (392, 494, 587)) * swell
    shimmer = sparkle(seconds) * swell * .6
    click = tone(1046, .25, 18, ((1, 1), (2, .3)))
    return norm(reverb(place(seconds, (0, pad, .4), (0, shimmer, 1), (0, click, .5)), .35, .3), .5)


def heal_team_healed():
    # The whole team is healed: a warm rising arpeggio that settles on a ringing chord.
    notes = (523, 659, 784, 1046)
    parts = [(i * .07, bell(f, 1.2, 3.5), .5) for i, f in enumerate(notes)]
    chord = sum(tone(f, 1.6, 2.2, ((1, 1), (2, .2))) for f in (523, 659, 784)) * .25
    return norm(reverb(place(1.8, *parts, (.28, chord, 1), (.2, sparkle(1.2) * decay(t(1.2), 3), .8)), .4, .3), .6)


def heal_serum():
    # Using a serum: the capsule hisses open, a few bubbles rise and a soft glow follows.
    hiss = band(noise(int(SR * .12)), 3000, 8000) * decay(t(.12), 30) * .4

    def bubble(f0, f1, seconds=.07):
        return tone(np.linspace(f0, f1, int(SR * seconds)), seconds, 25)

    glow = tone(880, .6, 5, ((1, 1), (2, .2))) + tone(1320, .6, 6) * .5
    return norm(reverb(place(.85, (0, hiss, 1), (.06, bubble(500, 900), .6), (.13, bubble(650, 1100), .5),
                             (.19, bubble(800, 1300), .45), (.24, glow, .35)), .25, .25), .5)


def heal_revive():
    # A Revive Serum: the bubbles, then a bright ascending phrase lifting the fainted back up.
    base = heal_serum()
    notes = (392, 523, 659, 784, 1046, 1318)
    parts = [(.25 + i * .06, bell(f, 1.0, 4), .45) for i, f in enumerate(notes)]
    chord = sum(tone(f, 1.4, 2.5, ((1, 1), (2, .2))) for f in (659, 784, 1046)) * .25
    return norm(reverb(place(2.0, (0, base, .7), *parts, (.6, chord, 1), (.5, sparkle(1.3) * decay(t(1.3), 2.5), 1)),
                       .45, .3), .6)


# ------------------------------------------------------------------ special abilities (chapter 2)
# Organic on purpose: air, fire, impacts, earth and static, never synth tones. Each ability also opens with the
# Spectrobe's own cry, played by the game, so these are only the physical part.

def seeded(seed):
    return np.random.default_rng(seed)


def env_ar(seconds, attack, release_rate):
    x = t(seconds)
    return np.minimum(1, x / max(attack, 1e-4)) * np.exp(-np.maximum(0, x - attack) * release_rate)


def whoosh(seconds, lo=250, hi=2500, peak=.5, seed=1):
    """Air pushed by a body: noise whose brightness and loudness rise to a peak and fall away."""
    x = t(seconds)
    n = seeded(seed).standard_normal(len(x))
    dark, bright = band(n, lo, lo * 3), band(n, hi / 3, hi)
    p = peak * seconds
    shape = np.where(x < p, (x / p) ** 2, np.exp(-(x - p) / (seconds - p + 1e-4) * 4))
    return (dark * (1 - shape * .6) + bright * shape) * shape


def crackle(seconds, density, lo=1500, hi=7000, seed=2, build=0.0):
    """Sparse random snaps (embers, static): each a tiny filtered click of random strength."""
    x = t(seconds)
    g = seeded(seed)
    prob = density / SR * (1 + build * x / seconds * 3)
    clicks = (g.random(len(x)) < prob) * g.random(len(x)) ** 2 * np.sign(g.standard_normal(len(x)))
    return band(clicks, lo, hi, 2) * 6


def fire_roar(seconds, seed=4):
    """Flames: a dark rushing noise that flickers."""
    x = t(seconds)
    n = seeded(seed).standard_normal(len(x))
    flicker = 1 + .5 * low(seeded(seed + 1).standard_normal(len(x)), 12) * 8
    return low(band(n, 60, 1200), 900) * np.clip(flicker, .2, 2)


def thud(seconds=.5, f=48, seed=5):
    """A heavy body or rock hitting the ground: a dull low burst, no ringing tone."""
    x = t(seconds)
    body = low(seeded(seed).standard_normal(len(x)), 160, 4) * np.exp(-x * 9) * 3
    knock = tone(f * 2 ** (-x * 1.5), seconds, 14) * .8
    return body + knock


def debris(seconds, density=900, seed=6):
    """Earth and pebbles: many small impacts thinning out."""
    x = t(seconds)
    g = seeded(seed)
    clicks = (g.random(len(x)) < density / SR * np.exp(-x * 4)) * g.random(len(x))
    return band(clicks, 600, 4500, 2) * 5 + low(seeded(seed + 1).standard_normal(len(x)), 300) * np.exp(-x * 6) * .4


def growl(seconds, f0=70, seed=7):
    """A throaty rumble: a jittery glottal pulse through two vowel-like resonances."""
    x = t(seconds)
    g = seeded(seed)
    f = f0 * (1 + .08 * low(g.standard_normal(len(x)), 6) * 10)
    phase = np.cumsum(f) / SR
    pulses = (np.diff(np.floor(phase), prepend=0) > 0).astype(float)
    src = pulses + g.standard_normal(len(x)) * .05
    return band(src, 300, 700, 2) * 1.0 + band(src, 900, 1400, 2) * .6


def gorabore_charge():
    # Shakor gathers static on its blade: crackles that grow denser, over a faint fizz.
    s = .65
    fizz = band(seeded(20).standard_normal(int(SR * s)), 3000, 9000) * (t(s) / s) ** 2 * .08
    return norm(place(s, (0, crackle(s, 120, 2000, 9000, 21, build=1), 1), (0, fizz, 1)), .45)


def gorabore_rush():
    # It shoots off: a fast rush of air with a burst of static snaps.
    return norm(place(.6, (0, whoosh(.55, 300, 3500, .3, 22), 1),
                      (0, crackle(.25, 400, 2000, 9000, 23) * env_ar(.25, .005, 10), .7)), .7)


def chawjaw_stoke():
    # Komanoto stokes the fire: a growl in its throat and flames catching with embers popping.
    s = .7
    build = (t(s) / s) ** 1.3
    return norm(place(s, (0, growl(s, 62, 31) * np.minimum(1, t(s) / .1), .7), (0, fire_roar(s, 32) * build, .9),
                      (0, crackle(s, 60, 1500, 6000, 33, build=1), .6)), .55)


def chawjaw_bite():
    # The jaws shut: teeth clacking together, the weight landing and a flare of flame.
    clack = band(seeded(30).standard_normal(int(SR * .02)), 2000, 7000) * decay(t(.02), 200)
    fwoomp = fire_roar(.55, 34) * env_ar(.55, .03, 6)
    return norm(reverb(place(.65, (0, clack, 1), (.012, clack, .6), (0, thud(.35, 70, 35), .7), (.02, fwoomp, .9),
                             (.03, crackle(.4, 150, 1500, 6000, 36) * decay(t(.4), 6), .6)), .2, .15), .8)


def turbinder_whirl():
    # One turn of Zozane's spin: a tight whoosh, played on each contact and pitched up as it speeds up.
    return norm(whoosh(.3, 350, 3000, .55, 41), .6)


def ability_impact():
    # A heavy landing: a dull thump with dust and pebbles.
    return norm(reverb(place(.8, (0, thud(.5, 50, 51), 1), (.01, debris(.7, 700, 52), .7)), .3, .2), .85)


def hammerlash_wave():
    # A shock wave tearing along the ground: the thump of the anchor, then rolling earth and stones.
    x = t(.9)
    roll = low(seeded(60).standard_normal(len(x)), 200) * np.sin(np.pi * x / .9) ** 1.5 * .8
    return norm(reverb(place(.95, (0, thud(.5, 45, 61), 1), (.03, roll, 1), (.05, debris(.85, 1200, 62), .8)), .35, .2), .85)


# ------------------------------------------------------------------ HUD (chapter 2), very soft on purpose

def hud_select():
    # Moving the team selection: a tiny dry tick.
    return norm(tone(2200, .05, 90, ((1, 1), (2, .2))), .3)


def hud_battle_in():
    # The HUD switches to battle mode: a soft two-note blip up with a faint swish.
    up = lambda f: tone(f, .12, 30, ((1, 1), (2, .15)))
    swish = band(seeded(70).standard_normal(int(SR * .15)), 1500, 5000) * np.sin(np.pi * t(.15) / .15) * .2
    return norm(place(.25, (0, swish, 1), (0, up(784), .6), (.06, up(1175), .6)), .3)


def hud_battle_out():
    # Back to exploring: the same blip going down.
    down = lambda f: tone(f, .12, 30, ((1, 1), (2, .15)))
    return norm(place(.22, (0, down(1175), .5), (.06, down(784), .5)), .25)


def hud_ability_ready():
    # The ability is ready again: a faint glassy ping.
    return norm(reverb(bell(1760, .35, 12), .2, .2), .25)


# ------------------------------------------------------------------ catalogue

SOUNDS = [
    ('excavation', 'dig_soil', dig_soil, 'Excavar tierra, arena o cobertura suelta en la mesa'),
    ('excavation', 'dig_rock', dig_rock, 'Excavar roca con el taladro, el piolet o el cincel'),
    ('excavation', 'layer_break', layer_break, 'Se rompe una capa entera de cobertura del tablero'),
    ('excavation', 'crack', crack, 'El espécimen pierde integridad'),
    ('excavation', 'shatter', shatter, 'El espécimen se rompe del todo'),
    ('excavation', 'repair', repair, 'La herramienta de recuperación repara el espécimen'),
    ('excavation', 'blast', blast, 'Explota una carga en el tablero'),
    ('excavation', 'warning', warning, 'Tensión, calor o gas llegan a un nivel peligroso'),
    ('excavation', 'complete', complete, 'Se extrae el espécimen'),
    ('excavation', 'perfect', perfect, 'Extracción con medalla (excavación perfecta)'),
    ('mineral', 'feed', mineral_feed, 'Un compañero se come un mineral'),
    ('mineral', 'chroma', mineral_chroma, 'Un mineral Chroma cambia el color de un compañero'),
    ('spectrobe', 'stat_up', stat_up, 'Sube una estadística al entrenar'),
    ('vortex', 'deflect', vortex_deflect, 'Una flecha rebota en un vórtice'),
    ('scanner', 'fossil', scanner_fossil, 'El escáner marca un fósil (suena por cada marca)'),
    ('scanner', 'mineral', scanner_mineral, 'El escáner marca un mineral (suena por cada marca)'),
    ('vortex', 'appear', vortex_appear, 'Aparece un vórtice en el mundo'),
    ('vortex', 'hum', vortex_hum, 'Zumbido del vórtice activo (se repite cada 5 s)'),
    ('vortex', 'approach', vortex_approach, 'Un vórtice te ha detectado y te persigue'),
    ('vortex', 'raid_start', vortex_raid_start, 'Empieza la incursión al tocar el vórtice'),
    ('vortex', 'cleared', vortex_cleared, 'Incursión superada (al recibir la recompensa)'),
    ('vortex', 'failed', vortex_failed, 'La incursión se cancela'),
    ('vortex', 'vanish', vortex_vanish, 'El vórtice se desvanece'),
    ('prizmod', 'open', prizmod_open, 'Se abre el Prizmod'),
    ('prizmod', 'close', prizmod_close, 'Se cierra el Prizmod'),
    ('prizmod', 'page', prizmod_page, 'Cambiar de página en el Prizmod'),
    ('villager', 'excavator_work', excavator_work, 'El aldeano excavador trabaja en su mesa'),
    ('spectrobe', 'swing', spectrobe_swing, 'Un Spectrobe adulto toma impulso para golpear'),
    ('spectrobe', 'sweep', spectrobe_sweep, 'Barrido giratorio de Spikan'),
    ('spectrobe', 'hit', spectrobe_hit, 'Un golpe de Spectrobe acierta a un Krawl'),
    ('spectrobe', 'smash', spectrobe_smash, 'Golpe contra el suelo (ondas del martillazo)'),
    ('spectrobe', 'charge', spectrobe_charge, 'Un Spectrobe carga su habilidad'),
    ('spectrobe', 'charged', spectrobe_charged, 'La habilidad está cargada'),
    ('spectrobe', 'deploy', spectrobe_deploy, 'Un miembro del equipo sale del Prizmod'),
    ('spectrobe', 'recall', spectrobe_recall, 'Un miembro del equipo vuelve al Prizmod'),
    ('spectrobe', 'part', spectrobe_part, 'Se equipa o quita una pieza'),
    ('spectrobe', 'evolve_glow', spectrobe_evolve_glow, 'La luz se reúne antes de evolucionar'),
    ('spectrobe', 'evolve_flash', spectrobe_evolve_flash, 'El destello de la evolución'),
    ('heal', 'pod_start', heal_pod_start, 'El pod de curación se enciende (dura el ciclo de 3 s)'),
    ('heal', 'team_healed', heal_team_healed, 'El pod termina: todo el equipo curado'),
    ('heal', 'serum', heal_serum, 'Usar un sérum'),
    ('heal', 'revive', heal_revive, 'Usar un Sérum Revivir'),
    ('ability', 'gorabore_charge', gorabore_charge, 'Gorabore: estática que se acumula en la cuchilla'),
    ('ability', 'gorabore_rush', gorabore_rush, 'Gorabore: Shakor sale disparado'),
    ('ability', 'chawjaw_stoke', chawjaw_stoke, 'Chawjaw: gruñido y fuego que prende en la boca'),
    ('ability', 'chawjaw_bite', chawjaw_bite, 'Chawjaw: las fauces ardientes se cierran'),
    ('ability', 'turbinder_whirl', turbinder_whirl, 'Turbinder: una vuelta del giro (en cada contacto)'),
    ('ability', 'impact', ability_impact, 'Aterrizaje pesado al final de Turbinder'),
    ('ability', 'hammerlash_wave', hammerlash_wave, 'Hammerlash: cada onda que rompe el suelo'),
    ('hud', 'select', hud_select, 'Cambiar de Spectrobe con las flechas'),
    ('hud', 'battle_in', hud_battle_in, 'El HUD pasa a modo combate'),
    ('hud', 'battle_out', hud_battle_out, 'El HUD vuelve a modo exploración'),
    ('hud', 'ability_ready', hud_ability_ready, 'La habilidad vuelve a estar lista'),
]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    entries = []
    for group, name, make, description in SOUNDS:
        data = make().astype(np.float32)
        file = OUT / f'{group}_{name}.ogg'
        # Re-encoding changes an OGG's bytes even when it sounds the same: only write new sounds,
        # or every sound when --all is given.
        if not file.exists() or '--all' in sys.argv:
            sf.write(file, data, SR, format='OGG', subtype='VORBIS')
        entries.append({
            'event': f'{group}.{name}',
            'group': group,
            'file': f'sounds/sfx/{group}_{name}.ogg',
            'seconds': round(len(data) / SR, 2),
            'description': description,
        })
        # Forty peaks for the waveform drawn on the preview page.
        chunks = np.array_split(np.abs(data), 40)
        entries[-1]['peaks'] = [round(float(c.max()), 3) for c in chunks]
        print(f'{group}.{name}: {len(data) / SR:.2f}s')
    MANIFEST.write_text(json.dumps(entries, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    write_preview(entries)


GROUPS = {
    'excavation': 'Mesa de excavación',
    'mineral': 'Minerales',
    'spectrobe': 'Spectrobes',
    'vortex': 'Vórtices',
    'scanner': 'Escáner',
    'prizmod': 'Prizmod',
    'villager': 'Aldeano excavador',
    'heal': 'Curación',
    'ability': 'Habilidades',
    'hud': 'HUD',
}


def write_preview(entries):
    """A local page to listen to every generated sound. It lives in art/, so it never ships in the jar."""
    template = PREVIEW_TEMPLATE.read_text(encoding='utf-8')
    # Embed each OGG as a data URI: browsers block file:// pages from loading audio in other folders.
    root = OUT.parent.parent
    sounds = [dict(e, src='data:audio/ogg;base64,' + base64.b64encode((root / e['file']).read_bytes()).decode())
              for e in entries]
    data = json.dumps({'groups': GROUPS, 'sounds': sounds}, ensure_ascii=False)
    PREVIEW.write_text(template.replace('/*DATA*/null', data), encoding='utf-8')


if __name__ == '__main__':
    main()
