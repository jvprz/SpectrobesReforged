"""Builds the 18x18 icon of the "Prism cubes" status effect from the original 16x16 cube sprite, centred with a
one-pixel transparent border (effect icons are drawn at 18x18, so the sprite keeps its pixels unscaled).

Run: python tools/art/build_cube_effect_icons.py
"""
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/spectrobesreforged'
SPRITE = ASSETS / 'textures/item/minerals/cube.png'
OUT = ASSETS / 'textures/mob_effect/prism_cubes.png'


def main():
    sprite = Image.open(SPRITE).convert('RGBA')
    icon = Image.new('RGBA', (18, 18), (0, 0, 0, 0))
    icon.alpha_composite(sprite, ((18 - sprite.width) // 2, (18 - sprite.height) // 2))
    icon.save(OUT)
    print(OUT)


if __name__ == '__main__':
    main()
