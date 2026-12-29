"""Build the player wiki and verify all local page links and anchors."""
from pathlib import Path
from html import escape
from html.parser import HTMLParser
from urllib.parse import urlsplit, unquote
import argparse
import json
import re
import shutil
import markdown


def table(headers, rows):
    return '\n'.join(['| ' + ' | '.join(headers) + ' |',
                      '| ' + ' | '.join(['---'] * len(headers)) + ' |'] +
                     ['| ' + ' | '.join(str(cell).replace('|', '\\|') for cell in row) + ' |'
                      for row in rows])


def load(path):
    return json.loads(path.read_text(encoding='utf-8-sig'))


def references(root, language="en"):
    resources = root / 'src/main/resources/data/spectrobesreforged'
    locale = {'en':'en_us','es':'es_es','fr':'fr_fr','de':'de_de','it':'it_it','pt-BR':'pt_br'}[language]
    names = load(root / f'src/main/resources/assets/spectrobesreforged/lang/{locale}.json')

    def item(identifier):
        identifier = identifier.split(':')[-1]
        return names.get('item.spectrobesreforged.' + identifier, identifier.replace('_', ' ').title())

    from item_cards import ItemCards
    cards = ItemCards(root, language)

    species = sorted((load(p) for p in (resources / 'entity/spectrobe').glob('*.json')),
                     key=lambda s: s['key'])
    # Adults come from evolving, never from a fossil.
    children = [s for s in species if s.get('stage', 'child') == 'child']
    assert species, 'No species definitions found'
    known = {s['key'] for s in species}
    stats = []
    evolutions = []
    for s in species:
        values = [f"{s['stats'][key]['base']} → {s['stats'][key]['max']}"
                  for key in ['hp', 'attack', 'defense']]
        icon='icon_0.png' if (root/'src/main/resources/assets/spectrobesreforged/textures/gui/icons'/(s['key']+'.png')).is_file() else '0.png'
        portrait='<a class="species-link" href="spectrobe-'+s['key']+'.html"><img class="item-icon" src="__GALLERY_ASSETS__/'+s['key']+'/'+icon+'" alt="" width="32" height="32" loading="lazy"><span>'+s['key'].capitalize()+'</span></a>'
        stats.append([portrait, s.get('stage', 'child').capitalize(), s['type'].capitalize(), *values,
                      str(s['range'] * 2) + ' blocks'])
        evolution = s['evolution']
        evolutions.append([s['key'].capitalize(), evolution['to'].capitalize(),
                           evolution['minerals_required'],
                           'Defined' if evolution['to'] in known else 'Not bundled'])

    biomes = []
    for element, group in [('Corona', 'hot'), ('Aurora', 'temperate'), ('Flash', 'cold')]:
        values = load(resources / f'tags/worldgen/biome/{group}.json')['values']
        biomes.append([element, ', '.join(v.split(':')[-1].replace('_', ' ').title() for v in values)])

    def biome_name(identifier):
        return identifier.split(':')[-1].replace('_', ' ').title()

    def species_link(key):
        icon = 'icon_0.png' if (root/'src/main/resources/assets/spectrobesreforged/textures/gui/icons'/(key+'.png')).is_file() else '0.png'
        return '<a class="species-link" href="spectrobe-'+key+'.html"><img class="item-icon" src="__GALLERY_ASSETS__/'+key+'/'+icon+'" alt="" width="32" height="32" loading="lazy"><span>'+key.capitalize()+'</span></a>'

    def rarity(minerals):
        return 'Rare' if minerals >= 6 else 'Uncommon' if minerals == 5 else 'Common'

    favorites = []
    for s in sorted(children, key=lambda s: (['corona', 'aurora', 'flash'].index(s['type']), -s['evolution']['minerals_required'], s['key'])):
        biomes_of = s.get('habitat', {}).get('favorite_biomes', [])
        favorites.append([species_link(s['key']), s['type'].capitalize(), rarity(s['evolution']['minerals_required']),
                          ', '.join(biome_name(b) for b in biomes_of)])

    drops = []
    for element in ['corona', 'aurora', 'flash']:
        loot = load(resources / f'loot_table/blocks/{element}_fossil_ore.json')
        fossils = []
        for pool in loot['pools']:
            for entry in pool['entries']:
                name = entry.get('name', '')
                if name.startswith('spectrobesreforged:raw_'):
                    for function in entry.get('functions', []):
                        if function.get('function') == 'minecraft:set_custom_data':
                            match = re.search(r'Fossil:"([a-z_]+)"', function.get('tag', ''))
                            if match: fossils.append('spectrobesreforged:' + match[1] + '_fossil')
                elif name.endswith('_fossil'):
                    fossils.append(name)
        drops.append([element.capitalize(), ', '.join(cards.icon(f) + ' (`' + f.split(':')[-1] + '`)' for f in fossils)])

    java = (root / 'src/main/java/com/jvprz/spectrobesreforged/common/registry/ModItems.java').read_text(encoding='utf-8')
    mineral_rows = []
    # Classic minerals are one MineralSpec row each: id, rarity, health, attack, defense.
    for match in re.finditer(r'new MineralSpec\("([a-z_]+)",\s*Rarity\.\w+,\s*(-?\d+),\s*(-?\d+),\s*(-?\d+)\)', java):
        identifier, *values = match.groups()
        cells = [f'{int(value):+d}' for value in values]
        mineral_rows.append([cards.icon('spectrobesreforged:'+identifier), '`' + identifier + '`', *cells])
    assert mineral_rows, 'No mineral registrations found'

    catalog=load(resources/'mineral_catalog.json')
    for entry in catalog:
        if entry['category'] in ('elemental','seed'):
            identifier=entry['id']
            mineral_rows.append([cards.icon('spectrobesreforged:'+identifier),'`'+identifier+'`',*[f'{value:+d}' for value in entry['stats']]])
    discoveries=table(['Item','ID','Category','Status'],[[cards.icon('spectrobesreforged:'+e['id']),'`'+e['id']+'`',e['category'],'Prepared / pending' if e['prepared'] else 'Active'] for e in catalog])

    ore_rows = []
    for tier in ['c', 'b', 'a', 'a_plus']:
        identifier = tier + '_mineral_ore'
        placements = load(resources / f'worldgen/placed_feature/{identifier}.json')['placement']
        height = next(p['height'] for p in placements if p['type'] == 'minecraft:height_range')
        loot = load(resources / f'loot_table/blocks/{identifier}.json')
        pool = []
        for loot_pool in loot['pools']:
            for entry in loot_pool['entries']:
                name = entry.get('name', '')
                if name == 'spectrobesreforged:' + identifier:
                    continue
                result = None
                for function in entry.get('functions', []):
                    if function.get('function') == 'minecraft:set_custom_data':
                        match = re.search(r'Mineral:"([a-z_]+)"', function.get('tag', ''))
                        if match: result = match[1]
                label = item(name) + (' → ' + item(result) if result else '')
                if label not in pool: pool.append(label)
        ore_rows.append([tier.upper().replace('_PLUS', '+'),
                         f"{height['min_inclusive']['absolute']} to {height['max_inclusive']['absolute']}",
                         ' / '.join(cards.icon('spectrobesreforged:raw_'+family+'_mineral')+' → '+cards.icon('spectrobesreforged:'+family+'_'+tier) for family in ['coronium','aurorium','flashium'])])

    krawl_rows = []
    for file in sorted((resources / 'entity/krawl').glob('*.json')):
        k = load(file)
        krawl_rows.append(['<a href="krawl-'+k['key'].replace('_','-')+'.html">'+k['name']+'</a>', k['element'].capitalize(), k['rank'].capitalize(),
                           k['stats']['hp'], k['stats']['attack'], k['stats']['defense']])
    result = {
        'BIOMES': table(['Element', 'Included biomes'], biomes),
        'FOSSIL_DROPS': table(['Ore element', 'Possible fossil items'], drops),
        'SPECIES': table(['Species', 'Form', 'Element', 'HP', 'Attack', 'Defense', 'Scan radius'], stats),
        'EVOLUTIONS': table(['Child', 'Configured target', 'Mineral threshold', 'Target definition'], evolutions),
        'FAVORITE_BIOMES': table(['Species', 'Element', 'Rarity', 'Favorite biomes'], favorites),
        'DISCOVERY_ITEMS': discoveries,
        'MINERALS': table(['Mineral', 'Item ID', 'HP', 'Attack', 'Defense'], mineral_rows),
        'MINERAL_ORES': table(['Tier', 'Y range', 'Non-Silk-Touch drops'], ore_rows),
        'RECIPES': cards.organized_recipes(),
        'PRIZMOD_RECIPE': cards.recipe('white_prizmod'),
        'INCUBATOR_RECIPE': cards.recipe('incubator'),
        'EXCAVATION_RECIPE': cards.recipe('excavation_table'),
        'POUCH_RECIPE': cards.recipe('mineral_pouch'),
        'HEALING_POD_RECIPE': cards.recipe('healing_pod'),
        'SERUM_RECIPES': '<div class="recipe-gallery">'+''.join(cards.recipe(k+'_serum') for k in ['basic','deluxe','super','total','revive'])+'</div>',
        'DYE_RECIPES': cards.group('dye_', 'prizmod'),
        'INCUBATOR_DYE_RECIPES': cards.group('dye_', 'incubator'),
        'ITEM_CREDITS': cards.credits(),
        'KRAWL': table(['Krawl', 'Element', 'Rank', 'HP', 'Attack', 'Armor'], krawl_rows)
    }
    hosts={'frozen':'ice','sandy':'sand','red_sandy':'red_sand','muddy':'mud'}
    def deposit_order(d):
        content=['corona','aurora','flash'].index(d['element']) if d['element'] else 3+['c','b','a','a_plus'].index(d['grade'])
        return list(hosts).index(d['host']),content
    environmental=[]
    for d in sorted(load(resources/'excavation_deposits.json'),key=deposit_order):
        if d['element'] and d['element']!={'frozen':'flash','muddy':'aurora','sandy':'corona','red_sandy':'corona'}[d['host']]: continue
        raw=hosts[d['host']]+'_raw_'+(d['element']+'_fossil' if d['element'] else {'frozen':'flashium','muddy':'aurorium','sandy':'coronium','red_sandy':'coronium'}[d['host']]+'_mineral')
        family={'frozen':'flashium','muddy':'aurorium','sandy':'coronium','red_sandy':'coronium'}[d['host']]
        identifier=d['id'] if d['element'] else d['host']+'_'+family+'_ore'
        row=[cards.icon('spectrobesreforged:'+identifier),cards.icon('spectrobesreforged:'+raw)]
        if row not in environmental: environmental.append(row)
    headers={'en':['Block','Raw specimen'],'es':['Bloque','Pieza en bruto'],'fr':['Bloc','Spécimen brut'],'de':['Block','Rohfund'],'it':['Blocco','Reperto grezzo'],'pt-BR':['Bloco','Peça bruta']}[language]
    result['ENVIRONMENTAL_ITEMS']=table(headers,environmental)
    from design_gallery import gallery
    from lineage import species_lines, krawl_families
    result['DESIGN_GALLERY'] = gallery(root, language)
    result['KRAWL_GALLERY'] = krawl_families(root, language)
    result.update({'TOOL_'+tool.upper(): cards.icon('spectrobesreforged:excavation_'+tool) for tool in ['drill','blower','recovery','piton','fire','water','vacuum','blower_s','giga','blast']})
    if language != 'en':
        terms = load(Path(__file__).parent / 'table_terms.json')[language]
        pattern = re.compile(r'\b(' + '|'.join(re.escape(k) for k in sorted(terms, key=len, reverse=True)) + r')\b')
        result = {key: ''.join(part if part.startswith('<') else pattern.sub(lambda match: terms[match[0]], part) for part in re.split(r'(<[^>]*>)', value)) for key, value in result.items()}
    result['SPECIES_LINES'] = species_lines(root, language)
    # Mystery stones: name, where they come from and what they hold, straight from the mod's own texts.
    stone_terms = {'en': (['Stone', 'Comes from', 'Contents'], 'Raw fossils', 'Raw minerals'),
                   'es': (['Piedra', 'Sale de', 'Contenido'], 'Fósiles en bruto', 'Minerales en bruto'),
                   'fr': (['Pierre', 'Provient de', 'Contenu'], 'Fossiles bruts', 'Minéraux bruts'),
                   'de': (['Stein', 'Stammt aus', 'Inhalt'], 'Rohfossilien', 'Rohmineralien'),
                   'it': (['Pietra', 'Proviene da', 'Contenuto'], 'Fossili grezzi', 'Minerali grezzi'),
                   'pt-BR': (['Pedra', 'Vem de', 'Conteúdo'], 'Fósseis brutos', 'Minerais brutos')}[language]
    stones = []
    for shape in ['skull', 'plate', 'piggy_bank', 'seed_pod', 'saucer', 'chest', 'question_mark', 'gift']:
        holds = re.sub(r'\s[^.!?]*[.!?]$', '', names['tooltip.spectrobesreforged.mystery_stone.' + shape].strip())
        stones.append([cards.icon('spectrobesreforged:mystery_stone_' + shape), stone_terms[1] if shape == 'skull' else stone_terms[2], holds])
    result['MYSTERY_STONES'] = table(stone_terms[0], stones)
    from diagrams import diagrams
    result.update(diagrams(root, language))
    from screenshots import screenshots
    result.update(screenshots(language))
    return result


class PageParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []
        self.ids = set()

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if 'id' in values:
            assert values['id'] not in self.ids, f'Duplicate anchor: {values["id"]}'
            self.ids.add(values['id'])
        for attribute in ['href', 'src'] + (['value'] if tag == 'option' else []):
            if attribute in values:
                self.links.append(values[attribute])


def validate(output):
    pages = {}
    for file in output.rglob('*.html'):
        parser = PageParser()
        parser.feed(file.read_text(encoding='utf-8'))
        pages[file.resolve()] = parser
    count = 0
    for source, page in pages.items():
        for link in page.links:
            parts = urlsplit(link)
            if parts.scheme or parts.netloc:
                continue
            target = (source.parent / unquote(parts.path)).resolve() if parts.path else source
            assert target.is_relative_to(output.resolve()), f'Link escapes site: {link}'
            assert target.is_file(), f'Broken link in {source.name}: {link}'
            if parts.fragment and target in pages:
                assert unquote(parts.fragment) in pages[target].ids, f'Broken anchor in {source.name}: {link}'
            count += 1
    print(f'Validated {len(pages)} HTML pages and {count} local links/assets.')


def build(root, docs, output):
    from wiki_site import render
    render(root, docs, output, references, validate)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root', type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument('--docs', type=Path)
    parser.add_argument('--output', type=Path)
    args = parser.parse_args()
    root = args.root.resolve()
    build(root, args.docs or root / 'docs', args.output or root / 'build/wiki')
