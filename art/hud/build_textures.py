"""Cut the hand-drawn Prizmod HUD sheet into the game's HUD textures.

Source: art/hud/prizmod-hud-sheet.png (100x100). Output: assets/spectrobesreforged/textures/gui/hud/.
Applied on top of the drawing, so redrawing the sheet and running this again updates the game:
- a soft, fixed stone mottling on the grey frame (name box and bars stay smooth for legibility);
- translucent portrait wells, like the vanilla hotbar slots;
- the wide panel's label redrawn as OUT / KO (blank while only selected) in the sheet's own 3x5 letters;
- a subtle red frame for fainted Spectrobes;
- an empty child panel, recoloured with the palette the sheet uses for the empty team slot;
- the battle card: the wide panel stretched to the width of a battle row (four slots and one wide panel), labelled AT;
- the raid's Krawl panel: the wide panel stretched for a full name, without LV, labelled HP and tinted vortex purple;
- the raid's compact Krawl slots (one per element) and the "+N" slot, from the team slots in the same purple;
- digit atlases (LV/HP in ice blue or red with a shadow, plus a slash for exact HP; scan range in white).

Run: python art/hud/build_textures.py
"""
import hashlib
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SHEET = ROOT / 'art/hud/prizmod-hud-sheet.png'
OUT = ROOT / 'src/main/resources/assets/spectrobesreforged/textures/gui/hud'

BODY, BAR = 0x96, 0x6b
MOTTLED = {0x96, 0xd1, 0x57, 0x5a, 0x6e, 0x45}  # body and edges of the filled and empty pieces
WELL = {(0x3b, 0x3b, 0x3b), (0x29, 0x29, 0x29)}
LABEL_YELLOW = (0xd1, 0xd1, 0x00)
KO_RED = (0xe0, 0x3c, 0x3c)
LETTERS = {
    'S': ['###', '#..', '###', '..#', '###'], 'E': ['###', '#..', '##.', '#..', '###'], 'L': ['#..', '#..', '#..', '#..', '###'],
    'O': ['###', '#.#', '#.#', '#.#', '###'], 'U': ['#.#', '#.#', '#.#', '#.#', '###'], 'T': ['###', '.#.', '.#.', '.#.', '.#.'],
    'K': ['#.#', '#.#', '##.', '#.#', '#.#'], 'A': ['###', '#.#', '###', '#.#', '#.#'],
    'H': ['#.#', '#.#', '###', '#.#', '#.#'], 'P': ['##.', '#.#', '##.', '#..', '#..'],
}
# LV / HP digits: 3x4, the height of the sheet's "LV" letters.
DIGITS = ['111101101111', '010110010111', '110001010111', '111011001111', '101101111001',
          '111110001110', '100111101111', '111001010010', '111111101111', '111101111001']
# Scan range digit: 3x5, centred in the 7x7 dial.
SCAN = ['111101101101111', '010110010010111', '110001010100111', '110001010001110', '101101111001001',
        '111100110001110', '011100111101111', '111001010010010', '111101111101111', '111101111001110']
SLASH = '001001010100'
# A battle row: four team slots and the selected wide panel, one pixel apart.
BATTLE_WIDTH = 4 * 31 + 63 + 4
# A raid Krawl panel: room for the longest Krawl name.
KRAWL_WIDTH = 95
ICE = ((200, 245, 255), (150, 225, 250), (20, 50, 80))
RED = ((255, 120, 120), (225, 70, 70), (70, 10, 10))


def noise(x, y, salt):
    return int.from_bytes(hashlib.md5(f'{x},{y},{salt}'.encode()).digest()[:2], 'big') / 65535


def mottle(sheet, density=.25, step=9):
    px = sheet.load()
    for y in range(sheet.height):
        for x in range(sheet.width):
            r, g, b, a = px[x, y]
            if a == 255 and r == g == b and r in MOTTLED and noise(x % 32, y % 31, 'v') < density:
                v = max(0, min(255, r + (step if noise(x % 32, y % 31, 'd') < .5 else -step)))
                px[x, y] = (v, v, v, 255)


def translucent(piece):
    px = piece.load()
    for y in range(piece.height):
        for x in range(piece.width):
            r, g, b, a = px[x, y]
            if a and (r, g, b) in WELL: px[x, y] = (r // 3, g // 3, b // 3, 186)
    return piece


def label(panel, word, colour):
    """The wide panel's label sits at (25,15), 3x5 letters one pixel apart."""
    px = panel.load()
    for y in range(15, 20):
        for x in range(25, 38):
            if px[x, y][:3] == LABEL_YELLOW: px[x, y] = (BODY, BODY, BODY, 255)
    x = 25
    for ch in word:
        for r, row in enumerate(LETTERS[ch]):
            for c, on in enumerate(row):
                if on == '#': px[x + c, 15 + r] = colour + (255,)
        x += 4
    return panel


def red_frame(piece, k=.25):
    """Tint only the grey frame; the portrait well, name box, bars, gem and text keep their colours."""
    px = piece.load()
    for y in range(piece.height):
        for x in range(piece.width):
            if 5 <= x <= 21 and 5 <= y <= 21: continue
            r, g, b, a = px[x, y]
            if a == 255 and abs(r - g) < 6 and abs(g - b) < 6 and r > 70 and r != BAR:
                px[x, y] = (min(255, int(r + (200 - r) * k * .5 + 40 * k)), int(g * (1 - k * .45)), int(b * (1 - k * .45)), a)
    return piece


def empty_palette(sheet):
    """Colour by colour, how the sheet turns a filled team slot (1,1) into the empty one (1,32)."""
    votes = {}
    for y in range(30):
        for x in range(31):
            src, dst = sheet.getpixel((1 + x, 1 + y)), sheet.getpixel((1 + x, 32 + y))
            votes.setdefault(src, {}).setdefault(dst, 0)
            votes[src][dst] += 1
    return {src: max(dst, key=dst.get) for src, dst in votes.items()}


def emptied(sheet, x0, y0, w, h):
    """A piece redrawn in the empty slot's colours; colours the slot lacks (the scan dial) become dark greys."""
    palette = empty_palette(sheet)
    out = sheet.copy()
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            c = sheet.getpixel((x, y))
            if c in palette: out.putpixel((x, y), palette[c])
            elif c[3]:
                lum = (c[0] * 299 + c[1] * 587 + c[2] * 114) / 1000
                v = int(0x35 + (0x6e - 0x35) * lum / 255)
                out.putpixel((x, y), (v, v, v, c[3]))
    return out


def stretched(panel, width):
    """The wide panel made longer: columns 34-49 run straight through the name box, middle and HP bar, so they
    repeat; the portrait side and the right cap (notch and gem socket) stay as drawn."""
    extra = width - panel.width
    out = Image.new('RGBA', (width, panel.height))
    out.paste(panel.crop((0, 0, 50, panel.height)), (0, 0))
    for i in range(extra): out.paste(panel.crop((34 + i % 16, 0, 35 + i % 16, panel.height)), (50 + i, 0))
    out.paste(panel.crop((50, 0, panel.width, panel.height)), (50 + extra, 0))
    return out


def without_hp_run(card):
    """The battle card draws its own framed HP gauge, so the panel's thin HP strip (rows 25-26 after the label)
    is painted over with the body texture of the rows just above and below it."""
    out = card.copy()
    for x in range(32, card.width - 9):
        out.putpixel((x, 25), card.getpixel((x, 23)))
        out.putpixel((x, 26), card.getpixel((x, 27)))
    return out


def without_bottom_labels(card):
    """No LV or HP strip on the bottom row: rows 24-27 take the body row just above them."""
    out = card.copy()
    for x in range(3, card.width - 9):
        for y in range(24, 28): out.putpixel((x, y), card.getpixel((x, 23)))
    return out


def vortex_tint(piece, hue=.77, saturation=.32):
    """The stone greys turn the purple of a Krawl vortex, keeping their lightness; coloured pixels (labels) stay."""
    import colorsys
    out = piece.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0 or max(r, g, b) - min(r, g, b) > 24: continue
            rr, gg, bb = colorsys.hls_to_rgb(hue, (r + g + b) / 765 * .78, saturation)
            px[x, y] = (round(rr * 255), round(gg * 255), round(bb * 255), a)
    return out


def digit_atlas():
    """Rows: ice digits, red digits, ice shadow, red shadow (4px pitch, 3x4 glyphs; glyph 10 is a slash), then
    white scan digits (3x5)."""
    atlas = Image.new('RGBA', (44, 21))
    for row, (top, bottom, shadow) in enumerate((ICE, RED)):
        for d, bits in enumerate(DIGITS + [SLASH]):
            for i, on in enumerate(bits):
                if on == '1':
                    x, y = d * 4 + i % 3, i // 3
                    atlas.putpixel((x, row * 4 + y), (top if y < 2 else bottom) + (255,))
                    atlas.putpixel((x, 8 + row * 4 + y), shadow + (255,))
    for d, bits in enumerate(SCAN):
        for i, on in enumerate(bits):
            if on == '1': atlas.putpixel((d * 4 + i % 3, 16 + i // 3), (255, 255, 255, 255))
    return atlas


def main():
    sheet = Image.open(SHEET).convert('RGBA')
    empty = emptied(sheet, 1, 63, 63, 30)
    mottle(sheet)
    mottle(empty)
    crop = lambda x, y, w, h: sheet.crop((x, y, x + w, y + h))
    OUT.mkdir(parents=True, exist_ok=True)
    pieces = {
        'slot_corona': crop(1, 1, 31, 30), 'slot_aurora': crop(33, 1, 31, 30), 'slot_flash': crop(65, 1, 31, 30),
        'slot_empty': crop(1, 32, 31, 30), 'child': crop(1, 63, 63, 30),
        'child_empty': empty.crop((1, 63, 64, 93)),
    }
    for element in ('corona', 'aurora', 'flash'):
        pieces[f'slot_{element}_fainted'] = red_frame(pieces[f'slot_{element}'].copy())
    panel = crop(34, 32, 63, 30)
    # Selected and in the Prizmod: no label, the wider panel already says it is the selected one.
    pieces['panel_sel'] = label(panel.copy(), '', LABEL_YELLOW)
    pieces['panel_out'] = label(panel.copy(), 'OUT', LABEL_YELLOW)
    pieces['panel_ko'] = red_frame(label(panel.copy(), 'KO', KO_RED))
    pieces['panel_krawl'] = vortex_tint(without_bottom_labels(stretched(label(panel.copy(), 'HP', LABEL_YELLOW), KRAWL_WIDTH)))
    for element in ('corona', 'aurora', 'flash'):
        pieces[f'slot_krawl_{element}'] = vortex_tint(without_bottom_labels(pieces[f'slot_{element}']))
    pieces['slot_krawl_more'] = vortex_tint(without_bottom_labels(pieces['slot_empty']))
    pieces['panel_battle'] = without_hp_run(stretched(label(panel.copy(), 'AT', LABEL_YELLOW), BATTLE_WIDTH))
    for name, piece in pieces.items(): translucent(piece).save(OUT / f'{name}.png')
    digit_atlas().save(OUT / 'digits.png')
    print('wrote', len(pieces) + 1, 'textures to', OUT.relative_to(ROOT))


if __name__ == '__main__':
    main()
