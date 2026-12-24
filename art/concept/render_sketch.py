"""Concept-sheet renders of the mod's own Spectrobe models, for the website.

For each species it writes, next to this script:
  <key>-lines.png  white edges (silhouette + face boundaries) on transparent, to tint with CSS masks
  <key>-color.png  the textured, shaded model on transparent
  <key>.json       size in blocks, for the drawing annotations

Run with the wiki's Python (Pillow):  python art/concept/render_sketch.py komainu aoi zoza segu
"""
import json, math, pathlib, sys
from PIL import Image, ImageChops, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools' / 'wiki'))
from block_icons import BlockIcons
from design_gallery import geometry

OUT = pathlib.Path(__file__).resolve().parent
SIZE = 900


def render(key, size=SIZE):
    species = json.loads((ROOT / f'src/main/resources/data/spectrobesreforged/entity/spectrobe/{key}.json').read_text(encoding='utf-8-sig'))
    texture_id = species['textures'][0]
    renderer = BlockIcons(ROOT)
    model = geometry(ROOT, key, texture_id)
    texture = renderer.texture('spectrobesreforged:' + texture_id)
    faces = [([BlockIcons.project(p) for p in q['points']], q['uv'], q.get('rotation', 0), q.get('shade', 1)) for q in model['quads']]
    raw = [p for q in model['quads'] for p in q['points']]
    span = [max(p[i] for p in raw) - min(p[i] for p in raw) for i in range(3)]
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
                if z <= depth[i]: continue  # larger projected z is nearer (BlockIcons draws it last)
                tu, tv = u, v
                for _ in range(rotation // 90): tu, tv = tv, 1 - tu
                tx = min(texture.width - 1, max(0, int((uv[0] + tu * (uv[2] - uv[0])) * texture.width / 16)))
                ty = min(texture.height - 1, max(0, int((uv[1] + tv * (uv[3] - uv[1])) * texture.height / 16)))
                r, g, bb, alpha = texture.getpixel((tx, ty))
                if alpha < 128: continue
                depth[i] = z; ident[i] = index; color[i] = (int(r * shade), int(g * shade), int(bb * shade), 255)
    return size, ident, color, span


def lines(size, ident, color):
    """Bold lines where the visible face changes; fine lines where the texture changes a lot."""
    bold = Image.new('L', (size, size), 0); fine = Image.new('L', (size, size), 0)
    bp = bold.load(); fp = fine.load()
    luma = [(0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]) for c in color]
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
    bold = bold.filter(ImageFilter.MaxFilter(3))
    return ImageChops.lighter(bold, fine)


def main(keys):
    for key in keys:
        size, ident, color, span = render(key)
        edge = lines(size, ident, color)
        mask = Image.new('RGBA', (size, size), (255, 255, 255, 0)); mask.putalpha(edge)
        mask.save(OUT / f'{key}-lines.png', optimize=True)
        img = Image.new('RGBA', (size, size)); img.putdata(color); img.save(OUT / f'{key}-color.png', optimize=True)
        info = {'width_blocks': round(span[0] / 16, 2), 'height_blocks': round(span[1] / 16, 2), 'length_blocks': round(span[2] / 16, 2)}
        (OUT / f'{key}.json').write_text(json.dumps(info), encoding='utf-8')
        print(key, info)


if __name__ == '__main__':
    main(sys.argv[1:] or ['komainu', 'aoi', 'zoza', 'segu'])
