"""Builds the Krawl vortex geometry, texture and glow mask.

The funnel keeps its eight twisted tiers. The square crown becomes a round, cloudy ring, and a dark
ground ring is added at its foot. Each face gets its own region of the atlas, painted procedurally:
flat pixel-art shading from a short violet palette (no gradients), with a darker core near the tip,
diagonal bands that follow the spin and glowing crests (stored in the _glowmask texture, which GeckoLib
renders at full brightness). One texel per unit keeps the pixels the same size as the creatures'.

Run from the repository root:  python tools/art/build_vortex_assets.py
"""
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'src/main/resources/assets/spectrobesreforged'
GEO = ASSETS / 'geo/entity/krawl/vortex.geo.json'
TEXTURE = ASSETS / 'textures/entity/krawl/vortex.png'
GLOW = ASSETS / 'textures/entity/krawl/vortex_glowmask.png'

SIZE = 128
DENSITY = 1  # one texel per model unit, like every Spectrobe and Krawl model

# Funnel tiers: (origin, size, y rotation). Same shape as before, so the animations and gas still fit.
BODY = [
    ([-0.325, 0, -0.325], [0.65, 3, 0.65], 0),
    ([-0.75, 2.5, -0.75], [1.5, 3.5, 1.5], -12),
    ([-1.35, 5.5, -1.35], [2.7, 3.5, 2.7], -24),
    ([-2.1, 8.5, -2.1], [4.2, 4.0, 4.2], -36),
    ([-3.1, 12, -3.1], [6.2, 4, 6.2], -48),
    ([-4.3, 15.5, -4.3], [8.6, 4.0, 8.6], -60),
    ([-5.75, 19, -5.75], [11.5, 4, 11.5], -72),
    ([-7.0, 22.5, -7.0], [14.0, 2.5, 14.0], -84),
]


class Atlas:
    """Shelf packer: every face gets its own rectangle with a one-texel gutter."""

    def __init__(self):
        self.x, self.y, self.row = 1, 1, 0

    def place(self, w, h):
        wi, hi = math.ceil(w), math.ceil(h)
        if self.x + wi + 1 > SIZE:
            self.x, self.y, self.row = 1, self.y + self.row + 1, 0
        if self.y + hi + 1 > SIZE:
            raise RuntimeError('vortex atlas is full')
        spot = (self.x, self.y)
        self.x += wi + 1
        self.row = max(self.row, hi)
        return spot


atlas = Atlas()
paint_jobs = []  # (kind, x, y, w, h, extra)


def face_sizes(size):
    x, y, z = size
    return {
        'north': (x, y), 'south': (x, y), 'east': (z, y), 'west': (z, y),
        'up': (x, z), 'down': (x, z),
    }


def cube(origin, size, rotation, pivot, kind, extra, faces=None):
    uv = {}
    for face, (w, h) in face_sizes(size).items():
        if faces and face not in faces:
            continue
        pw, ph = w * DENSITY, h * DENSITY
        px, py = atlas.place(pw, ph)
        uv[face] = {'uv': [px, py], 'uv_size': [round(pw, 6), round(ph, 6)]}
        paint_jobs.append((kind, px, py, pw, ph, dict(extra, face=face)))
    return {'origin': origin, 'size': size, 'pivot': pivot, 'rotation': [0, rotation, 0], 'uv': uv}


body = [cube(o, s, r, [0, o[1] + s[1] / 2, 0], 'body', {'tier': i}) for i, (o, s, r) in enumerate(BODY)]

# Break up the skyline without adding cubes. Adjacent ledges never share a horizontal plane.
crown = []
for k in range(8):
    base = 24.12 + (k % 4) * .09
    height = (4, 3, 3, 5, 3, 4, 3, 3)[k]
    crown.append(cube([-3.7, base, 6.5], [7.4, height, 2.5], k * 45,
                      [0, 25.5, 0], 'crown', {'outer': False, 'sector': k}))
for k in range(8):
    base = 22.88 + (k % 4) * .32
    depth = (3, 2, 4, 3, 2, 3, 4, 2)[k]
    crown.append(cube([-2.5, base, 8.5], [5, 2 + k % 2, depth], 22.5 + k * 45,
                      [0, 24, 0], 'crown', {'outer': True, 'sector': k}))

# Ground ring: a flat, top-facing decal that stays on the ground while the funnel bobs.
ring = [cube([-14, 0.25, -14], [28, 0, 28], 0, [0, 0, 0], 'ring', {}, faces=['up'])]

geometry = {
    'format_version': '1.12.0',
    'minecraft:geometry': [{
        'description': {
            'identifier': 'geometry.krawl_vortex',
            'texture_width': SIZE,
            'texture_height': SIZE,
            'visible_bounds_width': 5,
            'visible_bounds_height': 5,
            'visible_bounds_offset': [0, 1.5, 0],
        },
        'bones': [
            {'name': 'vortex_root', 'pivot': [0, 0, 0]},
            {'name': 'spiral_body', 'pivot': [0, 0, 0], 'parent': 'vortex_root', 'cubes': body},
            {'name': 'cloud_crown', 'pivot': [0, 0, 0], 'parent': 'vortex_root', 'cubes': crown},
            {'name': 'ground_ring', 'pivot': [0, 0, 0], 'cubes': ring},
        ],
    }],
}

# ---------------------------------------------------------------- painting

tex = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
glow = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
T, G = tex.load(), glow.load()

# A short palette, as in the hand-painted creature textures.
CORE = (16, 10, 32)
SHADOW = (35, 18, 59)
DEEP = (57, 28, 91)
PLUM = (92, 40, 138)
VIOLET = (148, 65, 212)
BRIGHT = (208, 122, 255)
SPARK = (255, 202, 255)
CLOUD = (62, 44, 99)
CLOUD_LIGHT = (106, 77, 146)


def put(x, y, color, alpha, glowing=False):
    T[x, y] = (*color, alpha)
    if glowing:
        G[x, y] = (255, 255, 255, 255)


def paint_body(x0, y0, w, h, tier, face):
    wi, hi = math.ceil(w), math.ceil(h)
    # Three broad, stepped currents continue across the four sides.
    for j in range(hi):
        for i in range(wi):
            if face in ('up', 'down'):
                dx, dy = i + .5 - wi / 2, j + .5 - hi / 2
                r = math.hypot(dx, dy) * 2 / wi
                angle = math.atan2(dy, dx)
                wave = math.sin(3 * angle + 7 * r)
                color = CORE if r < .4 else (PLUM if wave > .45 else SHADOW)
                if face == 'up' and tier == 7 and .42 < r < .88 and wave > .72:
                    color = BRIGHT if wave > .95 else VIOLET
                put(x0 + i, y0 + j, color, 245, color == BRIGHT)
                continue
            side = ('north', 'east', 'south', 'west').index(face)
            u = (side + (i + .5) / w) / 4
            height = BODY[tier][0][1] + h - j - .5
            phase = (3 * u - height / 7 + tier * .10) % 1
            color = SHADOW if j == hi - 1 else DEEP
            if phase < .16:
                color = CORE
            elif phase < .32:
                color = PLUM
            elif phase < .53:
                color = VIOLET
                if phase < .45 and tier > 1:
                    color = SPARK if phase < .345 and tier > 3 else BRIGHT
            elif phase < .68:
                color = PLUM
            if tier < 2:
                color = VIOLET if j == 1 else (PLUM if j == 2 else SHADOW)
            put(x0 + i, y0 + j, color, 238, color in (BRIGHT, SPARK))


def paint_crown(x0, y0, w, h, outer, face, sector):
    wi, hi = math.ceil(w), math.ceil(h)
    for j in range(hi):
        for i in range(wi):
            # Pool light under the overhang, with only a few incandescent pixels.
            run = (i + sector * 3) % 7
            if face == 'down':
                color = VIOLET if outer and run < 3 else PLUM
            elif face == 'up':
                color = CLOUD_LIGHT if j == 0 and run < 4 else CLOUD
                if j == hi - 1:
                    color = DEEP
            elif j == hi - 1:
                color = (BRIGHT, VIOLET, PLUM, DEEP, SHADOW, PLUM, VIOLET)[run]
                if outer and sector % 3 == 0 and run == 0:
                    color = SPARK
            elif j == 0:
                color = CLOUD_LIGHT if run < 2 else CLOUD
            else:
                color = CLOUD if run in (0, 1, 2) and j == 1 else SHADOW
            put(x0 + i, y0 + j, color, 250, color in (BRIGHT, SPARK))


def paint_ring(x0, y0, w, h):
    # Three hooked arms, with transparent gaps rather than a solid disc.
    for j in range(int(h)):
        for i in range(int(w)):
            x, y = i + .5 - w / 2, j + .5 - h / 2
            r = math.hypot(x, y)
            phase = (math.atan2(y, x) * 3 / math.tau - r * .12) % 1
            if r < 3:
                put(x0 + i, y0 + j, CORE, 175)
            elif r < 11 and phase < .6:
                color = VIOLET if phase < .12 and r > 6 else SHADOW
                put(x0 + i, y0 + j, color, 180 if color == VIOLET else 118)
            elif 11 <= r < 12.3 and phase < .7:
                color = BRIGHT if phase < .14 else PLUM
                put(x0 + i, y0 + j, color, 218, color == BRIGHT)
            elif 12.3 <= r < 13.7 and .12 < phase < .22:
                put(x0 + i, y0 + j, VIOLET, 200)


for kind, x, y, w, h, extra in paint_jobs:
    if kind == 'body':
        paint_body(x, y, w, h, extra['tier'], extra['face'])
    elif kind == 'crown':
        paint_crown(x, y, w, h, extra['outer'], extra['face'], extra['sector'])
    else:
        paint_ring(x, y, w, h)

GEO.write_text(json.dumps(geometry, indent=2) + '\n', encoding='utf-8')
tex.save(TEXTURE)
glow.save(GLOW)
faces = sum(len(c['uv']) for c in body + crown + ring)
print(f'vortex: {len(body) + len(crown) + len(ring)} cubes, {faces} faces, atlas used up to row {atlas.y + atlas.row}')
