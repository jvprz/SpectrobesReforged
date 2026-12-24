"""Blueprint-style renders of the bundled creature models: line art plus one colored render per variant.

Output per creature (assets/concept/<key>/): lines.png (white strokes on transparent, tinted with a CSS
mask), <variant>.png (textured model), and a size summary used by the gallery annotations. Renders are
cached on disk by model + texture digest, so rebuilding the wiki only redraws what changed.
"""
import hashlib, json, math, shutil
from pathlib import Path
from PIL import Image, ImageChops, ImageFilter
from block_icons import BlockIcons
from design_gallery import geometry, load

SIZE = 640
RENDERER_VERSION = 'concept-1'


def rasterize(model, texture, size=SIZE):
    faces = [([BlockIcons.project(p) for p in q['points']], q['uv'], q.get('rotation', 0), q.get('shade', 1)) for q in model['quads']]
    vertices = [p for pts, *_ in faces for p in pts + [tuple(pts[1][i] + pts[2][i] - pts[0][i] for i in range(3))]]
    lo = [min(p[i] for p in vertices) for i in range(2)]; hi = [max(p[i] for p in vertices) for i in range(2)]
    scale = (size * .86) / max(hi[i] - lo[i] for i in range(2))
    offset = [(size - (hi[i] - lo[i]) * scale) / 2 - lo[i] * scale for i in range(2)]
    depth = [-math.inf] * (size * size); ident = [-1] * (size * size); color = [(0, 0, 0, 0)] * (size * size)
    for index, (pts, uv, rotation, shade) in enumerate(faces):
        a, b, d = [(p[0] * scale + offset[0], p[1] * scale + offset[1], p[2]) for p in pts]
        ex, ey = b[0] - a[0], b[1] - a[1]; fx, fy = d[0] - a[0], d[1] - a[1]
        det = ex * fy - ey * fx
        if abs(det) < 1e-9: continue
        xs = [a[0], b[0], d[0], b[0] + d[0] - a[0]]; ys = [a[1], b[1], d[1], b[1] + d[1] - a[1]]
        for py in range(max(0, math.floor(min(ys))), min(size, math.ceil(max(ys)))):
            for px in range(max(0, math.floor(min(xs))), min(size, math.ceil(max(xs)))):
                qx, qy = px + .5 - a[0], py + .5 - a[1]
                u = (qx * fy - qy * fx) / det; v = (ex * qy - ey * qx) / det
                if not (0 <= u < 1 and 0 <= v < 1): continue
                z = a[2] + u * (b[2] - a[2]) + v * (d[2] - a[2])
                i = py * size + px
                if z <= depth[i]: continue  # larger projected z is nearer, as in BlockIcons
                tu, tv = u, v
                for _ in range(rotation // 90): tu, tv = tv, 1 - tu
                tx = min(texture.width - 1, max(0, int((uv[0] + tu * (uv[2] - uv[0])) * texture.width / 16)))
                ty = min(texture.height - 1, max(0, int((uv[1] + tv * (uv[3] - uv[1])) * texture.height / 16)))
                r, g, bb, alpha = texture.getpixel((tx, ty))
                if alpha < 128: continue
                depth[i] = z; ident[i] = index; color[i] = (int(r * shade), int(g * shade), int(bb * shade), 255)
    image = Image.new('RGBA', (size, size)); image.putdata(color)
    return image, ident


def line_art(size, ident, image):
    """Bold strokes where the visible face changes; fine strokes where the texture changes sharply."""
    bold = Image.new('L', (size, size), 0); fine = Image.new('L', (size, size), 0)
    bp = bold.load(); fp = fine.load()
    pixels = list(image.getdata()); luma = [.3 * c[0] + .59 * c[1] + .11 * c[2] for c in pixels]
    for y in range(size):
        row = y * size
        for x in range(size):
            here = ident[row + x]
            for dx, dy in ((1, 0), (0, 1)):
                nx, ny = x + dx, y + dy
                inside = nx < size and ny < size
                there = ident[ny * size + nx] if inside else -1
                if here != there:
                    bp[x, y] = 255
                    if inside: bp[nx, ny] = 255
                elif here >= 0 and abs(luma[row + x] - luma[ny * size + nx]) > 55:
                    fp[x, y] = 150
    strokes = ImageChops.lighter(bold.filter(ImageFilter.MaxFilter(3)), fine)
    art = Image.new('RGBA', (size, size), (255, 255, 255, 0)); art.putalpha(strokes)
    return art


def _digest(model, textures):
    data = json.dumps([{k: v for k, v in q.items() if k != 'texture'} for q in model['quads']], sort_keys=True).encode()
    h = hashlib.sha256(RENDERER_VERSION.encode() + data)
    for t in textures: h.update(t.tobytes())
    return h.hexdigest()[:20]


def _sheet(root, renderer, key, family, texture_ids, target, cache):
    model = geometry(root, key, texture_ids[0], family=family)
    textures = [renderer.texture('spectrobesreforged:' + t) for t in texture_ids]
    raw = [p for q in model['quads'] for p in q['points']]
    span = [max(p[i] for p in raw) - min(p[i] for p in raw) for i in range(3)]
    info = {'width': round(span[0] / 16, 2), 'height': round(span[1] / 16, 2), 'length': round(span[2] / 16, 2), 'variants': len(textures)}
    stored = cache / _digest(model, textures)
    if not (stored / 'lines.png').is_file():
        stored.mkdir(parents=True, exist_ok=True)
        for number, texture in enumerate(textures):
            image, ident = rasterize(model, texture)
            if number == 0: line_art(SIZE, ident, image).save(stored / 'lines.png', optimize=True)
            image.save(stored / f'{number}.png', optimize=True)
    target.mkdir(parents=True, exist_ok=True)
    for file in stored.iterdir(): shutil.copy2(file, target / file.name)
    return info


def species_textures(root, key):
    """Runtime texture paths (ModelResources ignores the JSON list): color_0 plus painted variants."""
    folder = root / f'src/main/resources/assets/spectrobesreforged/textures/entity/spectrobe/{key}'
    return [f'entity/spectrobe/{key}/{key}_color_{i}' for i in range(3) if (folder / f'{key}_color_{i}.png').is_file()]


def copy_concepts(root, output):
    """Render every creature into output/<key>/ and return {key: size info}."""
    renderer = BlockIcons(root); cache = root / 'build' / 'wiki-cache' / 'concept'; result = {}
    for path in sorted((root / 'src/main/resources/data/spectrobesreforged/entity/spectrobe').glob('*.json')):
        key = load(path)['key']; textures = species_textures(root, key)
        if textures: result[key] = _sheet(root, renderer, key, 'spectrobe', textures, output / key, cache)
    for path in sorted((root / 'src/main/resources/data/spectrobesreforged/entity/krawl').glob('*.json')):
        key = load(path)['key']
        result['krawl-' + key] = _sheet(root, renderer, key, 'krawl', ['entity/krawl/' + key], output / ('krawl-' + key), cache)
    return result


def sizes(root):
    """Size info without rendering (for page generation that runs before assets are copied)."""
    out = {}
    for family, folder in (('spectrobe', 'spectrobe'), ('krawl', 'krawl')):
        for path in sorted((root / f'src/main/resources/data/spectrobesreforged/entity/{folder}').glob('*.json')):
            key = load(path)['key']
            texture = species_textures(root, key)[:1] if family == 'spectrobe' else ['entity/krawl/' + key]
            if not texture: continue
            model = geometry(root, key, texture[0], family=family)
            raw = [p for q in model['quads'] for p in q['points']]
            span = [max(p[i] for p in raw) - min(p[i] for p in raw) for i in range(3)]
            variants = len(species_textures(root, key)) if family == 'spectrobe' else 1
            out[key if family == 'spectrobe' else 'krawl-' + key] = {'width': round(span[0] / 16, 2), 'height': round(span[1] / 16, 2), 'length': round(span[2] / 16, 2), 'variants': variants}
    return out
