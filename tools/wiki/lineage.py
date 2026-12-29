"""Evolution lines of Spectrobes and families of Krawl, with every color and custom part a player can see."""
from html import escape
import json
import re

ELEMENTS = ['corona', 'aurora', 'flash']

UI = {
'en': dict(child='Child', adult='Adult', evolved='Evolved', soon='Not in the mod yet', colors='Colors', parts='Upgrade',
           original='Original', variant='Variant', base='Standard', family='{name} family', variants='Variants', form='Form', line='Line'),
'es': dict(child='Cría', adult='Adulto', evolved='Evolucionado', soon='Aún no está en el mod', colors='Colores', parts='Mejora',
           original='Original', variant='Variante', base='Normal', family='Familia {name}', variants='Variantes', form='Forma', line='Línea'),
'fr': dict(child='Enfant', adult='Adulte', evolved='Évolué', soon='Pas encore dans le mod', colors='Couleurs', parts='Amélioration',
           original='Original', variant='Variante', base='Standard', family='Famille {name}', variants='Variantes', form='Forme', line='Lignée'),
'de': dict(child='Kind', adult='Erwachsen', evolved='Entwickelt', soon='Noch nicht im Mod', colors='Farben', parts='Upgrade',
           original='Original', variant='Variante', base='Standard', family='{name}-Familie', variants='Varianten', form='Form', line='Linie'),
'it': dict(child='Cucciolo', adult='Adulto', evolved='Evoluto', soon='Non ancora nel mod', colors='Colori', parts='Potenziamento',
           original='Originale', variant='Variante', base='Normale', family='Famiglia {name}', variants='Varianti', form='Forma', line='Linea'),
'pt-BR': dict(child='Filhote', adult='Adulto', evolved='Evoluído', soon='Ainda não está no mod', colors='Cores', parts='Melhoria',
              original='Original', variant='Variante', base='Normal', family='Família {name}', variants='Variantes', form='Forma', line='Linha'),
}
LOCALES = {'en': 'en_us', 'es': 'es_es', 'fr': 'fr_fr', 'de': 'de_de', 'it': 'it_it', 'pt-BR': 'pt_br'}


def load(path):
    return json.loads(path.read_text(encoding='utf-8-sig'))


def custom_parts(root):
    """(form, species, type) for every upgrade registered in CustomParts.java, e.g. ('spincher', 'spikan', 'ATTACK')."""
    java = (root / 'src/main/java/com/jvprz/spectrobesreforged/common/feature/spectrobe/parts/CustomParts.java').read_text(encoding='utf-8')
    return [(form, species, kind) for species, kind, form in re.findall(r'Part\.upgrade\("([a-z_]+)",\s*Type\.([A-Z]+),\s*"([a-z_]+)"\)', java)]


def upgrade_item(species, kind):
    """The item that turns a species into a form: spikan_attack_upgrade."""
    return f'{species}_{kind.lower()}_upgrade'


def color_count(root, species):
    """Distinct color textures bundled for a species (the gallery skips duplicates the same way)."""
    from creature_pages import variants
    return [color for color, _, _ in variants(root, species, 'spectrobe')]


# Shown on the "no custom part" button: an empty part slot.
EMPTY_SLOT = '<svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><rect x="5" y="5" width="14" height="14" rx="3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-dasharray="3 2.4"/></svg>'


def look_selector(root, species, ui, names, parts, ids=False):
    """Equal icon buttons: one per color, then one per custom part (with an empty slot for none)."""
    key = species['key']
    icons = root / 'src/main/resources/assets/spectrobesreforged/textures/gui/icons'
    color_buttons = []
    for index, color in enumerate(color_count(root, species)):
        label = ui['original'] if color == 0 else f"{ui['variant']} {color}"
        icon = key + ('' if color == 0 else f'_color_{color}') + '.png'
        picture = (f'<img src="__GALLERY_ASSETS__/{key}/icon_{color}.png" alt="" width="24" height="24">' if (icons / icon).is_file()
                   else f'<span class="form-swatch">{color + 1}</span>')
        anchor = f' id="variant-{color}"' if ids else ''
        color_buttons.append(f'<button type="button"{anchor} data-color="{color}" aria-pressed="{str(index == 0).lower()}" aria-label="{escape(label, quote=True)}" title="{escape(label, quote=True)}">{picture}</button>')
    groups = ''
    if len(color_buttons) > 1:
        groups += f'<div class="form-looks" role="group" aria-label="{escape(ui["colors"], quote=True)}">{"".join(color_buttons)}</div>'
    own = [(part, kind) for part, owner, kind in parts if owner == key]
    if own:
        buttons = [f'<button type="button" data-part="" aria-pressed="true" aria-label="{escape(ui["base"], quote=True)}" title="{escape(ui["base"], quote=True)}">{EMPTY_SLOT}</button>']
        for part, kind in own:
            label = f"{part.capitalize()} · {names.get('item.spectrobesreforged.' + upgrade_item(key, kind), '')}"
            buttons.append(f'<button type="button" data-part="{part}_" aria-pressed="false" aria-label="{escape(label, quote=True)}" title="{escape(label, quote=True)}">'
                           f'<img src="__GALLERY_ASSETS__/{key}/{upgrade_item(key, kind)}.png" alt="" width="24" height="24"></button>')
        groups += f'<div class="form-looks" role="group" aria-label="{escape(ui["parts"], quote=True)}">{"".join(buttons)}</div>'
    return groups


def _form_card(root, species, stage, ui, names, parts):
    key = species['key']; name = key.capitalize(); element = species.get('type', '')
    groups = look_selector(root, species, ui, names, parts)
    footer = f'<footer>{groups}</footer>' if groups else ''
    return (f'<article class="form-card" data-form-card data-base="__GALLERY_ASSETS__/{key}/">'
            f'<img src="__GALLERY_ASSETS__/{key}/0.png" alt="{escape(name)}" width="160" height="160" loading="lazy" data-form-image data-anim>'
            f'<header><a class="card-link" href="spectrobe-{key}.html">{escape(name)}</a>'
            f'<span class="form-meta"><span class="bp-dot {element}" title="{element.capitalize()}"></span>{escape(ui[stage])}</span></header>'
            f'{footer}</article>')


def _missing_card(key, stage, ui):
    return (f'<article class="form-card form-missing"><span class="form-placeholder" aria-hidden="true">?</span>'
            f'<header><span class="form-name">{escape(key.capitalize())}</span>'
            f'<span class="form-meta">{escape(ui[stage])} · {escape(ui["soon"])}</span></header></article>')


def species_lines(root, language):
    """Every line from its Child, in Prizmod order: bundled forms show all their looks, the rest are placeholders."""
    ui = UI[language]
    data = root / 'src/main/resources/data/spectrobesreforged/entity'
    names = load(root / f'src/main/resources/assets/spectrobesreforged/lang/{LOCALES[language]}.json')
    bundled = {s['key']: s for s in map(load, (data / 'spectrobe').glob('*.json'))}
    planned = {s['key']: s for s in map(load, (data / 'spectrobe_upcoming').glob('*.json'))} if (data / 'spectrobe_upcoming').is_dir() else {}
    every = planned | bundled
    parts = custom_parts(root)
    rows = []
    for child in sorted((s for s in bundled.values() if s.get('stage', 'child') == 'child'), key=lambda s: s['id']):
        chain = [child['key']]
        while len(chain) < 3:
            following = every.get(chain[-1], {}).get('evolution', {}).get('to')
            if not following: break
            chain.append(following)
        cards = []
        for stage, key in zip(['child', 'adult', 'evolved'], chain):
            cards.append(_form_card(root, bundled[key], stage, ui, names, parts) if key in bundled else _missing_card(key, stage, ui))
        ids = [every[k]['id'] for k in chain if 'id' in every.get(k, {})]
        rows.append(f'<li class="species-line" id="line-{child["key"]}"><span class="line-no">#{min(ids):03d} – #{max(ids):03d}</span>{"".join(cards)}</li>')
    return '<ol class="species-lines" role="list">' + ''.join(rows) + '</ol>'


def krawl_families(root, language):
    """One card per Krawl family: the family's namesake first, then its variants by element."""
    ui = UI[language]
    krawl = [load(p) for p in sorted((root / 'src/main/resources/data/spectrobesreforged/entity/krawl').glob('*.json'))]
    families = {}
    for k in krawl:
        families.setdefault(k.get('family') or k['key'], []).append(k)
    order = sorted(families, key=lambda f: (len(families[f]) == 1, f))
    cards = []
    for family in order:
        members = sorted(families[family], key=lambda k: (k['key'] != family, ELEMENTS.index(k['element']), k['name']))
        lead = members[0]
        title = ui['family'].format(name=lead['name']) if len(members) > 1 else lead['name']
        dots = ''.join(f'<span class="bp-dot {e}" title="{e.capitalize()}"></span>' for e in ELEMENTS if any(m['element'] == e for m in members))
        # Another form of the same Krawl (swar_flash next to swar) shares its row and is picked with a button.
        keys = {m['key'] for m in members}
        alternate = {m['key'] for m in members if any(m['key'].startswith(other + '_') for other in keys)}
        rows = [[m] + [o for o in members if o['key'].startswith(m['key'] + '_') and o['key'] in alternate] for m in members if m['key'] not in alternate]
        items = []
        for forms in rows:
            m = forms[0]
            link = (f'<a href="krawl-{m["key"].replace("_", "-")}.html" data-family-member data-image="__GALLERY_ASSETS__/krawl/{m["key"]}.png" data-name="{escape(m["name"], quote=True)}"'
                    f'{" aria-current=\"true\"" if m is lead else ""}><img src="__GALLERY_ASSETS__/krawl/{m["key"]}.png" alt="" width="32" height="32" loading="lazy">'
                    f'<span data-family-name>{escape(m["name"])}</span>')
            if len(forms) == 1:
                items.append(f'<li>{link}<span class="bp-dot {m["element"]}" title="{m["element"].capitalize()}"></span></a></li>')
                continue
            buttons = ''.join(
                f'<button type="button" aria-pressed="{str(f is m).lower()}" aria-label="{escape(f["name"], quote=True)}" title="{escape(f["name"], quote=True)}"'
                f' data-href="krawl-{f["key"].replace("_", "-")}.html" data-image="__GALLERY_ASSETS__/krawl/{f["key"]}.png" data-name="{escape(f["name"], quote=True)}">'
                f'<span class="bp-dot {f["element"]}"></span></button>' for f in forms)
            items.append(f'<li class="has-forms">{link}</a><span class="family-forms" role="group" aria-label="{escape(ui["form"], quote=True)}">{buttons}</span></li>')
        items = ''.join(items)
        cards.append(f'<article class="family-card" id="family-{family}" data-family-card>'
                     f'<header><h3>{escape(title)}</h3><span class="family-elements">{dots}</span></header>'
                     f'<a class="family-preview" href="krawl-{lead["key"].replace("_", "-")}.html" data-family-link>'
                     f'<img src="__GALLERY_ASSETS__/krawl/{lead["key"]}.png" alt="{escape(lead["name"], quote=True)}" width="160" height="160" loading="lazy" data-family-image data-anim></a>'
                     f'<div class="family-variants"><p>{escape(ui["variants"])}</p><ul role="list">{items}</ul></div></article>')
    return '<div class="family-grid">' + ''.join(cards) + '</div>'


def render_parts(root, renderer, output):
    """Each upgrade form on every color of its species, plus the upgrade's item icon for the selector."""
    import shutil
    from design_gallery import geometry
    from animated import IdleRenderer
    idle = IdleRenderer(root)
    assets = root / 'src/main/resources/assets/spectrobesreforged'
    data = root / 'src/main/resources/data/spectrobesreforged/entity/spectrobe'
    for part, owner, kind in custom_parts(root):
        species = load(data / f'{owner}.json')
        geo = assets / f'geo/entity/spectrobe/{owner}_{part}.geo.json'
        assert geo.is_file(), f'Missing custom part model: {geo.name}'
        folder = output / owner; folder.mkdir(parents=True, exist_ok=True)
        icon = assets / f'textures/item/parts/{upgrade_item(owner, kind)}.png'
        if icon.is_file(): shutil.copy2(icon, folder / icon.name)
        for color in color_count(root, species):
            # Like ModelResources: a form with its own painted texture uses it, otherwise the species' texture.
            texture = f'entity/spectrobe/{owner}/{owner}_{part}_color_{color}'
            if not (assets / f'textures/{texture}.png').is_file(): texture = f'entity/spectrobe/{owner}/{owner}_color_{color}'
            renderer.render(geometry(root, f'{owner}_{part}', texture), folder / f'{part}_{color}.png', size=160)
            # The upgrade models keep the species' bones, so they play the species' idle.
            idle.render('spectrobe', owner, texture, folder / f'{part}_{color}.webp', model=f'{owner}_{part}')
