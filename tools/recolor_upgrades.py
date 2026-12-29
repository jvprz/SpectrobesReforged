"""Paint the two upgrade templates (art/parts) in each Adult's color 0 and refresh their item models.

The templates use a five-tone frame and a three-tone symbol; each species maps those tones to its own body
and accent colors. Add a species to PALETTES (and to CustomParts.java) and run this again.
Usage: python tools/recolor_upgrades.py
"""
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/spectrobesreforged'
FRAME = ['#330e0e', '#501515', '#642727', '#713131', '#834141']   # template frame, dark to light
SYMBOL = ['#2098b6', '#4ac7c7', '#5fe5e5']                         # template symbol, dark to light

# species: (frame from its body, symbol from its accent), both dark to light, taken from <species>_color_0.png.
PALETTES = {
    'spikan': (['#063337', '#075055', '#086c6d', '#168482', '#2ca294'], ['#d4ba78', '#f4df9a', '#fff3c4']),
    'zozane': (['#945511', '#bc8618', '#d89214', '#f6bf14', '#ffe339'], ['#2e1b54', '#513385', '#8956bf']),
    'shakor': (['#330c50', '#591482', '#811cb4', '#a935d7', '#df68fc'], ['#519999', '#99d3d5', '#dbf3ef']),
    'komanoto': (['#542223', '#8e332c', '#b94638', '#d66150', '#f58b72'], ['#69928b', '#94c7bb', '#c9f3dc']),
}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def paint(template, frame, symbol):
    swap = {rgb(a): rgb(b) for a, b in zip(FRAME + SYMBOL, frame + symbol)}
    image = Image.open(template).convert('RGBA')
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = image.getpixel((x, y))
            if a:
                if (r, g, b) not in swap: raise SystemExit(f'{template.name}: unexpected color {r, g, b} at {x},{y}')
                image.putpixel((x, y), swap[(r, g, b)] + (a,))
    return image


def main():
    for species, (frame, symbol) in PALETTES.items():
        for kind in ['attack', 'defense']:
            item = f'{species}_{kind}_upgrade'
            image = paint(ROOT / f'art/parts/{kind}_upgrade.png', frame, symbol)
            image.save(ASSETS / f'textures/item/parts/{item}.png')
            (ASSETS / f'models/item/{item}.json').write_text(json.dumps(
                {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'spectrobesreforged:item/parts/{item}'}}, indent=2) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
