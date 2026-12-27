"""Krawl roster: every Krawl family and variant planned for the mod, with the property and HP read from the
Spectrobes fan wiki (spectrobes.fandom.com, 2026-12-27, data only) and proposed mod stats.

Scale: Blova (wiki 300 HP) is the mod's 20 HP baseline. Wiki HP grows with how late a Krawl appears, which is
too steep for Minecraft, so mod HP follows the square root: hp = 20 * sqrt(wiki / 300). Attack and defense grow
more gently. Krawl without a wiki HP (the Subar family is Krawl dust in Beyond the Portals; Akadar, Aodar and
Midar are passive incubator training dummies) get an estimate, flagged in the output.

Run: python art/krawl/build_roster.py   ->  art/krawl/roster.json and art/krawl/roster.md
"""
import json
import math
from pathlib import Path

HERE = Path(__file__).parent

# family: [(name, wiki property, wiki HP or None)] -- the first entry names the family and its shared model.
FAMILIES = {
    'Blova': [('Blova', 'flash/aurora', 300), ('Viblova', 'aurora', 1100), ('Blovant', 'corona', 1540),
              ('Plasova', 'flash', 750), ('Moldova', 'flash', 1000), ('Petrova', 'aurora', 420), ('Pildova', 'flash', 2000)],
    'Swar': [('Swar', 'corona/flash', 400), ('Bagrax', 'aurora', 2160), ('Cacswar', 'aurora', 420),
             ('Swatrap', 'aurora/flash', 450), ('Swatwig', 'flash', 1310), ('Swarmec', 'corona', 1500)],
    'Zepi': [('Zepi', 'corona', 380), ('Vizepi', 'aurora', 760), ('Psyzepi', 'flash', 1500), ('Zepiore', 'corona', 560),
             ('Volzepi', 'corona', 1690), ('Zepice', 'flash', 420)],
    'Eela': [('Eela', 'corona', 410), ('Greela', 'aurora', 250), ('Iseela', 'flash', 600), ('Rokeela', 'corona', 770),
             ('Muteela', 'aurora', 1700), ('Midova', 'aurora', 1300)],
    'Subar': [('Subar', 'flash', None), ('Vizbar', 'aurora', None), ('Plabic', 'corona', None), ('Stobic', 'flash', None),
              ('Isobic', 'flash', None), ('Frozbic', 'flash', None), ('Gasubar', 'corona', None)],
    'Gris': [('Gris', 'corona', 350), ('Grisen', 'aurora', 600), ('Grisbon', 'corona/flash', 1320), ('Grishell', 'corona', 700)],
    'Rach': [('Rach', 'flash/aurora', 1120), ('Greech', 'aurora', 1550), ('Bagrach', 'aurora', 1300), ('Gearach', 'flash', 1900),
             ('Molrach', 'corona', 650), ('Metrach', 'corona', 1000)],
    'Mulnoot': [('Mulnoot', 'corona', 800), ('Frozoot', 'aurora', 400), ('Volnoot', 'corona', 1380), ('Gazoot', 'flash', 2390)],
    'Cree': [('Cree', 'corona', 1090), ('Greep', 'aurora', 1960), ('Creebag', 'corona', 1350)],
    'Pentic': [('Pentic', 'flash', 320), ('Pentix', 'corona', 900), ('Pentorg', 'flash', 840)],
    'Edar': [('Edar', 'flash', 750), ('Akadar', 'corona', None), ('Aodar', 'flash', None), ('Midar', 'aurora', None)],
    'Virmoss': [('Virmoss', 'flash', 980), ('Virpillar', 'aurora', 700)],
}
# Krawl already in the mod keep their id and property (read from the mod's data, so this stays current).
DATA = HERE.parents[1] / 'src/main/resources/data/spectrobesreforged/entity/krawl'
IN_MOD = {d['key']: d for d in (json.loads(f.read_text(encoding='utf-8')) for f in sorted(DATA.glob('*.json')))}
FAMILY_MODEL = {'Blova', 'Swar', 'Zepi'}
DUMMIES = {'Akadar', 'Aodar', 'Midar'}


def estimate(family, index):
    """Wiki HP is missing: Subar variants climb from a basic 300; incubator dummies stay basic."""
    return 300 if family == 'Edar' else 300 + 150 * index


def stats(wiki_hp):
    f = wiki_hp / 300
    hp = max(14, round(20 * math.sqrt(f)))
    attack = max(3, round(4 * f ** .3))
    defense = max(1, round(2 * f ** .3))
    rank = 'basic' if wiki_hp < 600 else 'medium' if wiki_hp < 1500 else 'strong'
    return hp, attack, defense, rank


def main():
    rows, next_id = [], max(d['id'] for d in IN_MOD.values()) + 1
    for family, members in FAMILIES.items():
        for i, (name, wiki_property, wiki_hp) in enumerate(members):
            key = name.lower()
            estimated = wiki_hp is None
            base_hp = estimate(family, i) if estimated else wiki_hp
            hp, attack, defense, rank = stats(base_hp)
            # The mod uses one property: the first one the wiki lists for dual-property Krawl.
            element = IN_MOD[key]['element'] if key in IN_MOD else wiki_property.split('/')[0]
            in_mod = key in IN_MOD
            rows.append({
                'key': key, 'name': name, 'family': family.lower(), 'id': IN_MOD[key]['id'] if in_mod else next_id,
                'element': element, 'wiki_property': wiki_property, 'wiki_hp': wiki_hp,
                'hp': hp, 'attack': attack, 'defense': defense, 'rank': rank,
                'aggressive': name not in DUMMIES, 'estimated': estimated,
                'status': 'in_mod' if in_mod else 'needs_texture' if family in FAMILY_MODEL else 'needs_model',
            })
            if not in_mod:
                next_id += 1
    (HERE / 'roster.json').write_text(json.dumps(rows, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    status = {'in_mod': 'En el mod', 'needs_texture': 'Falta textura', 'needs_model': 'Falta modelo'}
    lines = ['# Krawl previstos', '',
             'Datos de la wiki fan de Spectrobes (propiedad y vida), consultada el 27-12-2026, y estadísticas propuestas '
             'para el mod. Escala: Blova (300 de vida en la wiki) = 20 de vida en el mod; la vida crece con la raíz cuadrada. '
             'Generado por `build_roster.py`.', '',
             '| Nº | Krawl | Familia | Propiedad | Vida wiki | Vida | Ataque | Defensa | Rango | Estado |',
             '| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |']
    for r in rows:
        wiki = str(r['wiki_hp']) if r['wiki_hp'] else '— (estimada)'
        note = ' · no ataca' if not r['aggressive'] else ''
        lines.append(f"| {r['id']} | {r['name']} | {r['family'].capitalize()} | {r['element'].capitalize()} | {wiki} | "
                     f"{r['hp']} | {r['attack']} | {r['defense']} | {r['rank']} | {status[r['status']]}{note} |")
    counts = {s: sum(1 for r in rows if r['status'] == s) for s in status}
    lines += ['', f"Total: {len(rows)} · en el mod {counts['in_mod']} · faltan texturas {counts['needs_texture']} · "
              f"faltan modelos {counts['needs_model']} (9 familias nuevas).", '',
              'Los Krawl que ya están en el mod conservan sus estadísticas actuales hasta la pasada de balance; '
              'aquí aparecen las propuestas para compararlas.', '']
    (HERE / 'roster.md').write_text('\n'.join(lines), encoding='utf-8')
    print(len(rows), counts)


if __name__ == '__main__':
    main()
