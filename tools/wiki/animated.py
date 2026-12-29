"""Animated idle previews: each creature's bundled idle animation rendered as a looping WebP.

The keyframes are sampled at a fixed rate, every frame is posed with design_gallery.geometry
and rasterized with numpy (the same projection and texture lookup as the static renders).
Results are cached by model, animation, texture and size, so rebuilds only redraw changes.
"""
import hashlib, json, math
import numpy as np
from PIL import Image
from block_icons import BlockIcons
from design_gallery import geometry, load

FPS = 15
MAX_FRAMES = 72
VERSION = 'idle-3'
SIZE = 160  # same as the static PNG renders
QUALITY = 'lossless'
ASSETS = 'src/main/resources/assets/spectrobesreforged'


def _animation_path(root, family, key):
    return root / ASSETS / f'animations/entity/{family}/{key}.animation.json'


def idle(root, family, key):
    """(length in seconds, bone channels) of the creature's idle animation, or None."""
    path = _animation_path(root, family, key)
    if not path.is_file(): return None
    animations = load(path).get('animations', {})
    name = next((n for n in animations if n.split('.')[-1] == 'idle'), None) or next((n for n in animations if 'idle' in n), None)
    if not name: return None
    data = animations[name]; bones = data.get('bones', {})
    if not bones: return None
    length = data.get('animation_length')
    if not length:
        times = [float(t) for channels in bones.values() for c in channels.values() if isinstance(c, dict) for t in c]
        length = max(times, default=0)
    return (float(length), bones) if length > 0 else None


def has_idle(root, family, key):
    return idle(root, family, key) is not None


def _vector(value):
    if isinstance(value, dict): value = value.get('vector', value.get('post', value.get('pre')))
    if isinstance(value, (int, float, str)): value = [value] * 3
    return [float(v) for v in value]


def sample(channel, time):
    """Linear interpolation between keyframes (the only mode the bundled animations use)."""
    if not isinstance(channel, dict): return _vector(channel)
    keys = sorted((float(t), _vector(v)) for t, v in channel.items())
    if time <= keys[0][0]: return keys[0][1]
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if time <= t1:
            f = (time - t0) / (t1 - t0) if t1 > t0 else 1
            return [x + (y - x) * f for x, y in zip(a, b)]
    return keys[-1][1]


def pose(bones, time):
    return {bone: {c: sample(v, time) for c, v in channels.items() if c in ('rotation', 'position', 'scale')}
            for bone, channels in bones.items()}


def frame_times(length):
    count = max(2, min(MAX_FRAMES, round(length * FPS)))
    return [length * i / count for i in range(count)], length * 1000 / count


def _projected(quads):
    out = []
    for q in quads:
        pts = [BlockIcons.project(p) for p in q['points']]
        out.append((pts, q['uv'], q.get('rotation', 0), q.get('shade', 1)))
    return out


def _bounds(faces):
    xs = []; ys = []
    for pts, *_ in faces:
        fourth = tuple(pts[1][i] + pts[2][i] - pts[0][i] for i in range(3))
        for p in pts + [fourth]: xs.append(p[0]); ys.append(p[1])
    return [min(xs), min(ys)], [max(xs), max(ys)]


def _fit(lo, hi, size, fill):
    scale = fill / max(hi[0] - lo[0], hi[1] - lo[1])
    return scale, [(size - (hi[i] - lo[i]) * scale) / 2 - lo[i] * scale for i in range(2)]


def rasterize(faces, texture, size, scale, offset):
    """Nearest face wins; texels under half alpha are skipped (as in concept_sheets.rasterize)."""
    tex = np.asarray(texture.convert('RGBA')); th, tw = tex.shape[:2]
    rgba = np.zeros((size, size, 4), np.uint8); depth = np.full((size, size), -np.inf)
    for pts, uv, rotation, shade in faces:
        a, b, d = [(p[0] * scale + offset[0], p[1] * scale + offset[1], p[2]) for p in pts]
        ex, ey = b[0] - a[0], b[1] - a[1]; fx, fy = d[0] - a[0], d[1] - a[1]
        det = ex * fy - ey * fx
        if abs(det) < 1e-9: continue
        xs = [a[0], b[0], d[0], b[0] + d[0] - a[0]]; ys = [a[1], b[1], d[1], b[1] + d[1] - a[1]]
        x0, x1 = max(0, math.floor(min(xs))), min(size, math.ceil(max(xs)))
        y0, y1 = max(0, math.floor(min(ys))), min(size, math.ceil(max(ys)))
        if x0 >= x1 or y0 >= y1: continue
        gy, gx = np.mgrid[y0:y1, x0:x1]
        qx = gx + .5 - a[0]; qy = gy + .5 - a[1]
        u = (qx * fy - qy * fx) / det; v = (ex * qy - ey * qx) / det
        mask = (u >= 0) & (u < 1) & (v >= 0) & (v < 1)
        if not mask.any(): continue
        z = a[2] + u * (b[2] - a[2]) + v * (d[2] - a[2])
        tu, tv = u, v
        for _ in range(rotation // 90): tu, tv = tv, 1 - tu
        tx = np.clip(((uv[0] + tu * (uv[2] - uv[0])) * tw / 16).astype(int), 0, tw - 1)
        ty = np.clip(((uv[1] + tv * (uv[3] - uv[1])) * th / 16).astype(int), 0, th - 1)
        texel = tex[ty, tx]
        window = depth[y0:y1, x0:x1]
        mask &= (texel[..., 3] >= 128) & (z > window)
        window[mask] = z[mask]
        colour = rgba[y0:y1, x0:x1]
        colour[mask, :3] = (texel[mask, :3] * shade).astype(np.uint8)
        colour[mask, 3] = 255
    return Image.fromarray(rgba, 'RGBA')


class IdleRenderer:
    """Poses each model once per frame and reuses the posed frames for every color."""

    def __init__(self, root):
        self.root = root; self.renderer = BlockIcons(root); self.cache = root / 'build' / 'wiki-cache' / 'idle'
        self._frames = {}

    def _posed(self, family, model, animation, texture):
        if (family, model) not in self._frames:
            length, bones = idle(self.root, family, animation); times, duration = frame_times(length)
            frames = [_projected(geometry(self.root, model, texture, family=family, pose=pose(bones, t))['quads']) for t in times]
            self._frames[(family, model)] = (frames, duration)
        return self._frames[(family, model)]

    def _digest(self, family, model, animation, texture, size):
        h = hashlib.sha256(f'{VERSION}|{FPS}|{size}|{QUALITY}'.encode())
        h.update((self.root / ASSETS / f'geo/entity/{family}/{model}.geo.json').read_bytes())
        h.update(_animation_path(self.root, family, animation).read_bytes())
        h.update(self.renderer.texture('spectrobesreforged:' + texture).tobytes())
        return h.hexdigest()[:24]

    def render(self, family, key, texture, target, size=SIZE, model=None):
        """Write target (.webp) with the idle loop of key; model renders an upgrade part instead,
        posed with its owner's idle. Framed like the static icons. False when there is no idle."""
        model = model or key
        if idle(self.root, family, key) is None: return False
        stored = self.cache / (self._digest(family, model, key, texture, size) + '.webp')
        if not stored.is_file():
            frames, duration = self._posed(family, model, key, texture)
            image = self.renderer.texture('spectrobesreforged:' + texture)
            lo = [min(_bounds(f)[0][i] for f in frames) for i in range(2)]
            hi = [max(_bounds(f)[1][i] for f in frames) for i in range(2)]
            scale, offset = _fit(lo, hi, size, size - 8)
            pictures = [rasterize(f, image, size, scale, offset) for f in frames]
            stored.parent.mkdir(parents=True, exist_ok=True)
            pictures[0].save(stored, save_all=True, append_images=pictures[1:], duration=round(duration), loop=0,
                             lossless=True, method=4)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(stored.read_bytes())
        return True
