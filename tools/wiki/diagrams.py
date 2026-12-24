"""Localized explanatory diagrams for the guides, as {{DIAGRAM_*}} placeholders.

Each diagram is plain HTML (or inline SVG for charts) styled by wiki.css, with real item and creature art.
Text lives in STRINGS; a language without its own entry falls back to English.
"""
from html import escape

ITEM = '__ITEM_ASSETS__/'
GALLERY = '__GALLERY_ASSETS__/'

STRINGS = {
    'en': {
        'loop': [('Explore', 'Find fossil ores; your child scans for them.', 'fossils'),
                 ('Excavate', 'Uncover the raw specimen at the table.', 'excavation'),
                 ('Awaken', 'The incubator brings the fossil to life.', 'awakening'),
                 ('Raise', 'Your companion lives in the Prizmod.', 'prizmod'),
                 ('Train', 'Feed minerals to grow its level and stats.', 'minerals')],
        'loop_label': 'The core loop',
        'path': ['Fossil ore', 'Raw fossil', 'Excavation table', 'Clean fossil', 'Incubator', 'Spectrobe'],
        'depth_title': 'How deep a fossil was buried changes what it can be',
        'depth_rows': [('Surface', 'Up to 12 blocks down · shallow pockets'), ('Middle', '13–48 blocks down'),
                       ('Deep', 'Deeper than 48 blocks or below Y 0')],
        'tiers': ['Common', 'Uncommon', 'Rare'],
        'color_title': 'Signal at the last tick → color',
        'color_ranges': ['0–5', '6–10', '11–16'],
        'variant': 'Variant',
        'xp_title': 'Mineral XP efficiency by level',
        'xp_axis': ['Level', 'Efficiency'],
        'raid': [('A vortex appears', '32–48 blocks away, outdoors'), ('It chases you', '5 blocks/s; sprint to escape'),
                 ('Contact', 'Three Krawl per player'), ('Clear every wave', 'Your child waits safely stored'),
                 ('Rewards', 'Minerals and XP for everyone')],
        'index_cols': ['Child', 'Adult', 'Evolved'],
        'index_notes': ['Your discoveries', 'Coming in Chapter 2', 'Further down the line'],
    },
    'es': {
        'loop': [('Explorar', 'Busca menas de fósil; tu cría las escanea.', 'fossils'),
                 ('Excavar', 'Descubre la pieza en bruto en la mesa.', 'excavation'),
                 ('Despertar', 'La incubadora da vida al fósil.', 'awakening'),
                 ('Criar', 'Tu compañero vive en el Prizmod.', 'prizmod'),
                 ('Entrenar', 'Dale minerales para subir su nivel y estadísticas.', 'minerals')],
        'loop_label': 'El ciclo de juego',
        'path': ['Mena de fósil', 'Fósil en bruto', 'Mesa de excavación', 'Fósil limpio', 'Incubadora', 'Spectrobe'],
        'depth_title': 'La profundidad a la que estaba el fósil cambia lo que puede ser',
        'depth_rows': [('Superficie', 'Hasta 12 bloques · bolsas superficiales'), ('Media', 'De 13 a 48 bloques'),
                       ('Profunda', 'Más de 48 bloques o bajo Y 0')],
        'tiers': ['Común', 'Poco común', 'Rara'],
        'color_title': 'Señal en el último tick → color',
        'color_ranges': ['0–5', '6–10', '11–16'],
        'variant': 'Variante',
        'xp_title': 'Eficiencia de XP de los minerales según el nivel',
        'xp_axis': ['Nivel', 'Eficiencia'],
        'raid': [('Aparece un vórtice', 'A 32–48 bloques, al aire libre'), ('Te persigue', '5 bloques/s; esprinta para escapar'),
                 ('Contacto', 'Tres Krawl por jugador'), ('Supera cada oleada', 'Tu cría espera guardada y a salvo'),
                 ('Recompensas', 'Minerales y XP para todos')],
        'index_cols': ['Cría', 'Adulto', 'Evolucionado'],
        'index_notes': ['Tus descubrimientos', 'Próximamente en el Capítulo 2', 'Más adelante'],
    },
}

def _load_extra():
    import json, pathlib
    for file in sorted((pathlib.Path(__file__).parent / 'diagram_strings').glob('*.json')):
        STRINGS.setdefault(file.stem, json.loads(file.read_text(encoding='utf-8')))


_load_extra()

# Relative chance of one species of each tier at each depth (mirrors FossilRarity.java).
WEIGHTS = [(10, 3, 0.5), (10, 5, 1.5), (8, 6, 3)]


def img(path, size, alt=''):
    return f'<img src="{escape(path, quote=True)}" alt="{escape(alt, quote=True)}" width="{size}" height="{size}" loading="lazy">'


def loop(s):
    icons = [GALLERY + 'komainu/0.png', ITEM + 'rendered/spectrobesreforged/excavation_table.png', ITEM + 'item/incubator.png',
             ITEM + 'item/prizmod/white_prizmod.png', ITEM + 'item/minerals/coronium_b.png']
    cards = ''.join(
        f'<a class="loop-step" href="{slug}.html"><span class="loop-number">{n}</span>{img(icon, 48)}'
        f'<strong>{escape(title)}</strong><span>{escape(text)}</span></a>'
        for n, ((title, text, slug), icon) in enumerate(zip(s['loop'], icons), 1))
    return f'<nav class="diagram loop" aria-label="{escape(s["loop_label"], quote=True)}">{cards}</nav>'


def path(s):
    icons = [ITEM + 'rendered/spectrobesreforged/corona_fossil_ore.png', ITEM + 'item/raw_corona_fossil.png',
             ITEM + 'rendered/spectrobesreforged/excavation_table.png', ITEM + 'item/fossil/komainu_fossil.png',
             ITEM + 'item/incubator.png', GALLERY + 'komainu/0.png']
    steps = '<span class="path-arrow" aria-hidden="true">→</span>'.join(f'<span class="path-step">{img(icon, 40)}<span>{escape(label)}</span></span>' for label, icon in zip(s['path'], icons))
    return f'<div class="diagram path" role="img" aria-label="{escape(" → ".join(s["path"]), quote=True)}">{steps}</div>'


def depth(s):
    rows = ''
    for (name, note), weights in zip(s['depth_rows'], WEIGHTS):
        total = sum(weights)
        bars = ''.join(f'<span class="tier tier-{i}" style="flex:{w / total:.3f}" title="{escape(t)}"></span>' for i, (w, t) in enumerate(zip(weights, s['tiers'])))
        rows += f'<div class="depth-row"><span class="depth-name"><strong>{escape(name)}</strong><small>{escape(note)}</small></span><span class="depth-bar">{bars}</span></div>'
    legend = ''.join(f'<span><i class="tier tier-{i}"></i>{escape(t)}</span>' for i, t in enumerate(s['tiers']))
    return f'<figure class="diagram depth"><figcaption>{escape(s["depth_title"])}</figcaption>{rows}<div class="legend">{legend}</div></figure>'


def colors(s):
    segments = ''.join(
        f'<span class="band band-{i}" style="flex:{w}"><b>{escape(r)}</b>{img(GALLERY + f"komainu/{i}.png", 56, "Komainu")}<small>{escape(s["variant"])} {i}</small></span>'
        for i, (r, w) in enumerate(zip(s['color_ranges'], (6, 5, 6))))
    return f'<figure class="diagram colors"><figcaption>{escape(s["color_title"])}</figcaption><div class="bands">{segments}</div></figure>'


def xp(s):
    points = [(1, 100), (25, 80), (50, 60), (75, 45), (100, 35)]
    w, h, pad = 420, 180, 34
    def x(level): return pad + (level - 1) / 99 * (w - pad - 12)
    def y(value): return h - pad - value / 100 * (h - pad - 14)
    line = ' '.join(f'{x(a):.1f},{y(b):.1f}' for a, b in points)
    dots = ''.join(f'<circle cx="{x(a):.1f}" cy="{y(b):.1f}" r="4"/><text x="{x(a):.1f}" y="{y(b) - 9:.1f}" text-anchor="middle">{b}%</text>' for a, b in points)
    ticks = ''.join(f'<text x="{x(a):.1f}" y="{h - pad + 16}" text-anchor="middle">{a}</text>' for a, _ in points)
    svg = (f'<svg viewBox="0 0 {w} {h}" role="img" aria-label="{escape(s["xp_title"], quote=True)}">'
           f'<line class="axis" x1="{pad}" y1="{h - pad}" x2="{w - 8}" y2="{h - pad}"/><line class="axis" x1="{pad}" y1="10" x2="{pad}" y2="{h - pad}"/>'
           f'<polyline points="{line}"/>{dots}{ticks}'
           f'<text class="label" x="{w - 8}" y="{h - 4}" text-anchor="end">{escape(s["xp_axis"][0])}</text></svg>')
    return f'<figure class="diagram chart"><figcaption>{escape(s["xp_title"])}</figcaption>{svg}</figure>'


def raid(s):
    icons = [None, None, GALLERY + 'krawl/blova.png', GALLERY + 'krawl/viblova.png', ITEM + 'item/minerals/coronium_b.png']
    def art(icon): return img(icon, 44) if icon else '<span class="vortex-icon" aria-hidden="true"></span>'
    steps = ''.join(f'<span class="flow-step">{art(icon)}<strong>{escape(t)}</strong><small>{escape(d)}</small></span>' for (t, d), icon in zip(s['raid'], icons))
    return f'<div class="diagram flow">{steps}</div>'


def index_lines(s):
    cells = ''.join(f'<span class="line-col"><strong>{escape(c)}</strong><small>{escape(n)}</small></span>' for c, n in zip(s['index_cols'], s['index_notes']))
    return f'<div class="diagram lines">{cells}</div>'


def diagrams(root, language):
    s = STRINGS.get(language, STRINGS['en'])
    result = {'DIAGRAM_LOOP': loop(s), 'DIAGRAM_PATH': path(s), 'DIAGRAM_DEPTH': depth(s), 'DIAGRAM_COLORS': colors(s),
              'DIAGRAM_XP': xp(s), 'DIAGRAM_RAID': raid(s), 'DIAGRAM_INDEX': index_lines(s)}
    return result
