package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Everything drawn inside the excavation board. The ground is painted pixel by pixel into a small texture whenever
 * the cells change: layer outlines are smoothed between cell centres, each layer mixes a few vanilla materials (read
 * from the block atlas, so resource packs apply), light comes from the top left with cast shadows, loose dust is
 * scattered grains, and fluids animate. Over it go the scanner highlight, gas, the breaking overburden and chips.
 */
public final class ExcavationBoardRenderer {

    public static final int CELL = ExcavationPuzzle.CELL_PIXELS,
        COLUMNS = ExcavationPuzzle.WIDTH,
        ROWS = ExcavationPuzzle.HEIGHT,
        BOARD_WIDTH = COLUMNS * CELL,
        BOARD_HEIGHT = ROWS * CELL;
    private static final int SPRITE_SIZE = ExcavationPuzzle.LEGACY_WIDTH * CELL;
    /** Height of the terrain cover; dug layers are 1 to 4 and cleared ground is 0. */
    private static final int COVER_LEVEL = 5;
    private static final ResourceLocation BOARD_TEXTURE = ResourceLocation.fromNamespaceAndPath(
        SpectrobesReforged.MODID, "dynamic/excavation_board");

    private String framedSpecimen;
    private int framedRotation = -1;
    private long framedRevision = -1;
    private SpecimenFraming specimenFraming;
    /** Specimen texture and mask key for the item id last drawn; resolved once, not every frame. */
    private int specimenItem = -1;
    private ResourceLocation specimenTexture;
    private String specimenKey;

    private DynamicTexture texture;
    private final int[] pixels = new int[BOARD_WIDTH * BOARD_HEIGHT];
    private final int[] levels = new int[BOARD_WIDTH * BOARD_HEIGHT];
    private long builtRevision = Long.MIN_VALUE, builtTick = Long.MIN_VALUE;
    private int builtKey = Integer.MIN_VALUE;
    private boolean animated;
    private final Map<String, Material> materials = new HashMap<>();

    /**
     * Draws the board contents, clipped to the board.
     *
     * @param bx screen x of the board's top-left corner
     * @param by screen y of the board's top-left corner
     */
    public void render(GuiGraphics g, ExcavationMenu menu, ExcavationEffects effects, int bx, int by, float partial,
            boolean scanning) {
        g.enableScissor(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT);
        int status = menu.value(3);
        if (status == 1) resolveSpecimen(menu.value(4));
        if (status == 1 && specimenTexture != null) drawSpecimen(g, menu, bx, by);
        if (status == 1) {
            paintGround(menu);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.blit(BOARD_TEXTURE, bx, by, 0, 0, BOARD_WIDTH, BOARD_HEIGHT, BOARD_WIDTH, BOARD_HEIGHT);
            RenderSystem.disableBlend();
        }
        if (status == 1 && menu.value(9) == 0 && scanning) for (int i = 0; i < ExcavationPuzzle.CELLS; i++)
            if ((menu.cell(i) & ExcavationPuzzle.FOSSIL) != 0) {
                int xx = bx + (i % COLUMNS) * CELL, yy = by + (i / COLUMNS) * CELL;
                g.fill(xx, yy, xx + CELL, yy + CELL, 0x804ccfdd);
            }
        if (status == 1 && menu.value(7) > 25) {
            int alpha = Math.min(130, menu.value(7));
            g.fill(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT, (alpha << 24) | 0x9e967b);
        }
        if (!ClientConfig.reducedMotion()) renderLayerBreak(g, menu, effects, bx, by, partial);
        for (var c : effects.chips()) {
            int color = c.puff ? ExcavationHolo.alpha(c.color, c.life / (float) c.maxLife) : c.color;
            g.fill(bx + (int) c.x, by + (int) c.y, bx + (int) c.x + c.size, by + (int) c.y + c.size, color);
        }
        g.disableScissor();
    }

    /** The colour last painted at a board pixel, for chips that fly off it. */
    public int colorAt(int x, int y) {
        if (x < 0 || y < 0 || x >= BOARD_WIDTH || y >= BOARD_HEIGHT) return 0xff968371;
        int color = pixels[y * BOARD_WIDTH + x];
        return (color >>> 24) == 255 ? color : 0xffd6c8a0;
    }

    /** Frees the board texture when the screen closes. */
    public void close() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(BOARD_TEXTURE);
            texture = null;
        }
        builtRevision = Long.MIN_VALUE;
    }

    private void resolveSpecimen(int itemId) {
        if (itemId == specimenItem) return;
        specimenItem = itemId;
        specimenTexture = null;
        specimenKey = null;
        if (itemId <= 0) return;
        var id = BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.byId(itemId));
        if (!id.getNamespace().equals(SpectrobesReforged.MODID)) return;
        boolean fossil = id.getPath().endsWith("_fossil");
        specimenTexture = ResourceLocation.fromNamespaceAndPath(
            SpectrobesReforged.MODID,
            "textures/item/" + (fossil ? "fossil/" : "minerals/") + id.getPath() + ".png"
        );
        specimenKey = fossil ? id.getPath().substring(0, id.getPath().length() - "_fossil".length()) : id.getPath();
    }

    private void drawSpecimen(GuiGraphics g, ExcavationMenu menu, int bx, int by) {
        int turns = menu.value(ExcavationTableBlockEntity.ROTATION_DATA) & 3;
        long revision = menu.specimenRevision();
        if (!Objects.equals(specimenKey, framedSpecimen) || turns != framedRotation || revision != framedRevision) {
            specimenFraming = SpecimenFraming.measure(ExcavationMasks.get(specimenKey), turns, menu::cell);
            framedSpecimen = specimenKey;
            framedRotation = turns;
            framedRevision = revision;
        }
        var frame = specimenFraming;
        if (frame == null) return;
        float scaleX = frame.scaleX(), scaleY = frame.scaleY();
        g.pose().pushPose();
        g.pose().translate(
            bx + (frame.buriedX() - frame.originalX() * scaleX) * CELL,
            by + (frame.buriedY() - frame.originalY() * scaleY) * CELL,
            0
        );
        g.pose().scale(scaleX, scaleY, 1);
        if (turns != 0) {
            g.pose().translate(turns <= 2 ? SPRITE_SIZE : 0, turns >= 2 ? SPRITE_SIZE : 0, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(turns * 90F));
        }
        g.blit(specimenTexture, 0, 0, 0, 0, SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- ground painting

    /** Three materials mixed in noise patches: {@code a} where the coarse noise is high, else {@code b}, else base. */
    private record Mix(String base, String a, String b, float ta, float tb) {
        Mix(String base, String a, String b) {
            this(base, a, b, .66F, .76F);
        }

        String pick(int index) {
            return MATERIAL_A[index] > ta ? a : MATERIAL_B[index] > tb ? b : base;
        }
    }

    /** Layers 3+, 2 and 1 (soil) for a terrain and rock. */
    private static Mix[] layers(int terrain, int rock) {
        boolean red = rock == ExcavationProfile.RED_SANDSTONE;
        return switch (terrain) {
            case ExcavationPuzzle.SAND -> red
                ? new Mix[] { new Mix("red_sandstone", "red_sandstone_top", "gravel", .62F, .84F),
                    new Mix("red_sandstone", "sandstone", "gravel", .74F, .8F),
                    new Mix("coarse_dirt", "red_sand", "gravel", .66F, .7F) }
                : new Mix[] { new Mix("sandstone", "sandstone_top", "gravel", .62F, .84F),
                    new Mix("sandstone", "red_sandstone", "gravel", .74F, .8F),
                    new Mix("coarse_dirt", "sand", "gravel", .66F, .7F) };
            case ExcavationPuzzle.ICE -> new Mix[] { new Mix("stone", "packed_ice", "snow", .66F, .82F),
                new Mix("andesite", "diorite", "calcite", .7F, .8F),
                new Mix("dirt", "gravel", "coarse_dirt", .72F, .55F) };
            case ExcavationPuzzle.LAVA -> new Mix[] { new Mix("basalt_side", "blackstone", "smooth_basalt", .64F, .74F),
                new Mix("deepslate", "blackstone", "magma", .7F, .86F),
                new Mix("coarse_dirt", "gravel", "blackstone", .66F, .75F) };
            case ExcavationPuzzle.WATER_TERRAIN -> new Mix[] { new Mix("stone", "clay", "gravel", .64F, .76F),
                new Mix("tuff", "clay", "andesite", .66F, .78F),
                new Mix("clay", "dirt", "gravel", .6F, .75F) };
            case ExcavationPuzzle.MUD -> new Mix[] { new Mix("packed_mud", "terracotta", "dirt"),
                new Mix("clay", "tuff", "packed_mud", .68F, .78F),
                new Mix("mud", "dirt", "coarse_dirt", .6F, .72F) };
            default -> switch (rock) {
                case ExcavationProfile.DEEPSLATE -> new Mix[] { new Mix("deepslate", "cobbled_deepslate", "tuff"),
                    new Mix("tuff", "deepslate", "cobblestone", .72F, .76F),
                    new Mix("dirt", "gravel", "coarse_dirt", .72F, .55F) };
                case ExcavationProfile.SANDSTONE -> new Mix[] { new Mix("sandstone", "sandstone_top", "gravel", .62F, .84F),
                    new Mix("sandstone", "cobblestone", "gravel", .74F, .8F),
                    new Mix("coarse_dirt", "sand", "gravel", .66F, .7F) };
                case ExcavationProfile.CLAY -> new Mix[] { new Mix("clay", "packed_mud", "gravel"),
                    new Mix("tuff", "clay", "andesite", .66F, .78F),
                    new Mix("clay", "dirt", "gravel", .6F, .75F) };
                case ExcavationProfile.RED_SANDSTONE -> new Mix[] {
                    new Mix("red_sandstone", "red_sandstone_top", "gravel", .62F, .84F),
                    new Mix("red_sandstone", "granite", "gravel", .74F, .8F),
                    new Mix("coarse_dirt", "red_sand", "gravel", .66F, .7F) };
                default -> new Mix[] { new Mix("stone", "andesite", "gravel"),
                    new Mix("tuff", "granite", "cobblestone", .72F, .76F),
                    new Mix("dirt", "gravel", "coarse_dirt", .72F, .55F) };
            };
        };
    }

    private static String coverTexture(int terrain, int rock) {
        return switch (terrain) {
            case 1 -> rock == ExcavationProfile.RED_SANDSTONE ? "red_sand" : "sand";
            case 2 -> "blue_ice";
            case 3 -> "lava_still";
            case 4 -> "water_still";
            case 5 -> "mud";
            default -> "stone";
        };
    }

    /** A block texture copied out of the atlas, every animation frame, as ARGB. */
    private static final class Material {
        final SpriteContents source;
        final int size, frames;
        final int[] argb;

        Material(SpriteContents source) {
            this.source = source;
            NativeImage image = source.getOriginalImage();
            size = Math.max(1, source.width());
            frames = Math.max(1, image.getHeight() / Math.max(1, source.height()));
            int height = Math.min(image.getHeight(), size * frames);
            argb = new int[size * height];
            for (int y = 0; y < height; y++) for (int x = 0; x < Math.min(size, image.getWidth()); x++) {
                int abgr = image.getPixelRGBA(x, y);
                argb[y * size + x] = (abgr & 0xff00ff00) | ((abgr & 0xff) << 16) | ((abgr >> 16) & 0xff);
            }
        }

        /** The texel under board pixel (x, y), tiled every 16 board pixels whatever the pack resolution. */
        int at(int x, int y, int frame) {
            int tx = (x & 15) * size / 16, ty = (y & 15) * size / 16 + (frame % frames) * size;
            return ty * size + tx < argb.length ? argb[ty * size + tx] : 0xff808080;
        }
    }

    private Material material(String name) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
            .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
            .apply(ResourceLocation.withDefaultNamespace("block/" + name));
        var known = materials.get(name);
        if (known != null && known.source == sprite.contents()) return known;
        var fresh = new Material(sprite.contents());
        materials.put(name, fresh);
        return fresh;
    }

    private static int cellLevel(ExcavationMenu menu, int x, int y) {
        int cell = menu.cell(Math.clamp(y, 0, ROWS - 1) * COLUMNS + Math.clamp(x, 0, COLUMNS - 1));
        return (cell & ExcavationPuzzle.COVER) != 0 ? COVER_LEVEL : Math.min(4, cell & 7);
    }

    /** Repaints the board texture when the cells, terrain or fluid animation frame changed. */
    private void paintGround(ExcavationMenu menu) {
        var minecraft = Minecraft.getInstance();
        long tick = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        int terrain = menu.value(10), rock = menu.value(18), opening = menu.value(9);
        int key = terrain * 1000 + rock * 10 + opening;
        boolean fresh = texture == null || builtRevision != menu.boardRevision() || builtKey != key;
        if (!fresh && !(animated && tick - builtTick >= 3 && !ClientConfig.reducedMotion())) return;
        if (texture == null) {
            texture = new DynamicTexture(BOARD_WIDTH, BOARD_HEIGHT, false);
            minecraft.getTextureManager().register(BOARD_TEXTURE, texture);
        }
        builtRevision = menu.boardRevision();
        builtKey = key;
        builtTick = tick;
        int frame = (int) (tick / 3);
        if (opening > 0) paintSurface(material(ExcavationProfile.openingTexture(opening, terrain, rock)), frame);
        else paintLayers(menu, terrain, rock, frame, tick);
        innerShadow();
        NativeImage image = texture.getPixels();
        if (image == null) return;
        for (int y = 0; y < BOARD_HEIGHT; y++) for (int x = 0; x < BOARD_WIDTH; x++) {
            int c = pixels[y * BOARD_WIDTH + x];
            image.setPixelRGBA(x, y, (c & 0xff00ff00) | ((c & 0xff) << 16) | ((c >> 16) & 0xff));
        }
        texture.upload();
    }

    /** The overburden before the first tap: one even material. */
    private void paintSurface(Material surface, int frame) {
        animated = surface.frames > 1;
        for (int y = 0; y < BOARD_HEIGHT; y++) for (int x = 0; x < BOARD_WIDTH; x++)
            pixels[y * BOARD_WIDTH + x] = shade(surface.at(x, y, frame), .92F + HEIGHT_NOISE[y * BOARD_WIDTH + x] * .12F);
    }

    private void paintLayers(ExcavationMenu menu, int terrain, int rock, int frame, long tick) {
        Mix[] mixes = layers(terrain, rock);
        Material cover = material(coverTexture(terrain, rock));
        animated = false;
        // 1. Levels: cell heights interpolated between cell centres, roughened, re-quantised per pixel.
        for (int py = 0; py < BOARD_HEIGHT; py++) for (int px = 0; px < BOARD_WIDTH; px++) {
            float u = (px + .5F) / CELL - .5F, v = (py + .5F) / CELL - .5F;
            int x0 = (int) Math.floor(u), y0 = (int) Math.floor(v);
            float fx = u - x0, fy = v - y0;
            float f = (cellLevel(menu, x0, y0) * (1 - fx) + cellLevel(menu, x0 + 1, y0) * fx) * (1 - fy)
                + (cellLevel(menu, x0, y0 + 1) * (1 - fx) + cellLevel(menu, x0 + 1, y0 + 1) * fx) * fy;
            f += (HEIGHT_NOISE[py * BOARD_WIDTH + px] - .5F) * .5F;
            levels[py * BOARD_WIDTH + px] = Math.clamp(Math.round(f), 0, COVER_LEVEL);
        }
        // 2. Materials, depth shading and the lit or shaded rim of each step.
        for (int py = 0; py < BOARD_HEIGHT; py++) for (int px = 0; px < BOARD_WIDTH; px++) {
            int index = py * BOARD_WIDTH + px, d = levels[index];
            if (d == 0) {
                pixels[index] = 0;
                continue;
            }
            int p;
            if (d == COVER_LEVEL) {
                animated |= cover.frames > 1;
                int cell = menu.cell(Math.min(ROWS - 1, py / CELL) * COLUMNS + Math.min(COLUMNS - 1, px / CELL));
                p = shade(cover.at(px, py, frame), Math.min(1F, .82F + .06F * ExcavationPuzzle.coverLayers(cell)));
                if (terrain == ExcavationPuzzle.WATER_TERRAIN) p = multiply(p, 63, 118, 228);
            } else {
                var mix = mixes[d >= 3 ? 0 : d == 2 ? 1 : 2];
                p = shade(material(mix.pick(index)).at(px, py, 0), d >= 3 ? .95F : d == 2 ? .78F : .74F);
                if (d == 1) p = blend(p, 0xff3c2c22, .2F);
            }
            int up = py > 0 ? levels[index - BOARD_WIDTH] : d, left = px > 0 ? levels[index - 1] : d;
            int down = py < BOARD_HEIGHT - 1 ? levels[index + BOARD_WIDTH] : d,
                right = px < BOARD_WIDTH - 1 ? levels[index + 1] : d;
            boolean edge = up < d || left < d || down < d || right < d;
            if (up < d || left < d) p = blend(p, 0xffffffff, .28F);
            else if (down < d || right < d) p = blend(p, 0xff000000, .45F);
            if (d == COVER_LEVEL) {
                if (terrain == ExcavationPuzzle.ICE && (px + py * 2) % 23 <= 1 && ICE_STREAK[index] > .55F)
                    p = blend(p, 0xffebfaff, .45F);
                else if (terrain == ExcavationPuzzle.LAVA && edge) p = 0xffffbe3c;
                else if (terrain == ExcavationPuzzle.WATER_TERRAIN && valueNoise(px + tick * .4F, py * 2, 7, 9) > .78F)
                    p = blend(p, 0xffc8e1ff, .35F);
            }
            pixels[index] = p;
        }
        // 3. Cast shadows from higher ground to the top left, lava glow, mineral flecks.
        for (int py = BOARD_HEIGHT - 1; py >= 0; py--) for (int px = BOARD_WIDTH - 1; px >= 0; px--) {
            int index = py * BOARD_WIDTH + px, d = levels[index];
            for (int k = 1; k <= 3; k++) {
                if (px < k || py < k || levels[index - k * BOARD_WIDTH - k] <= d) continue;
                pixels[index] = darken(pixels[index], k == 1 ? .42F : k == 2 ? .26F : .12F);
                break;
            }
            if (terrain == ExcavationPuzzle.LAVA && d > 0 && d < COVER_LEVEL && nearLava(px, py))
                pixels[index] = blend(pixels[index], 0xffff781e, .22F);
            if (d >= 2 && d < COVER_LEVEL && hash(px, py, 77) % 900 == 0) pixels[index] = 0xffe8ece6;
        }
        // 4. Loose dust: a few scattered grains per dusty cell.
        int[] dust = { 0xffeee3bd, 0xffd6c8a0, 0xffc7b586, 0xfff7edd1 };
        for (int i = 0; i < ExcavationPuzzle.CELLS; i++) {
            int cell = menu.cell(i);
            if ((cell & ExcavationPuzzle.DUST) == 0 || (cell & ExcavationPuzzle.COVER) != 0) continue;
            int x = i % COLUMNS, y = i / COLUMNS;
            for (int grain = 0; grain < 2 + hash(x, y, 1) % 3; grain++) {
                int gx = x * CELL + (int) (hash(x, y, grain, 2) % CELL), gy = y * CELL + (int) (hash(x, y, grain, 4) % CELL);
                int size = hash(x, y, grain, 6) % 3 == 0 ? 2 : 1, color = dust[(int) (hash(x, y, grain, 8) % 4)];
                for (int a = 0; a < size; a++) for (int b = 0; b < size; b++)
                    if (gx + a < BOARD_WIDTH && gy + b < BOARD_HEIGHT) pixels[(gy + b) * BOARD_WIDTH + gx + a] = color;
            }
        }
    }

    private boolean nearLava(int px, int py) {
        return levelAt(px - 3, py) == COVER_LEVEL || levelAt(px + 3, py) == COVER_LEVEL
            || levelAt(px, py - 3) == COVER_LEVEL || levelAt(px, py + 3) == COVER_LEVEL;
    }

    private int levelAt(int x, int y) {
        return levels[Math.clamp(y, 0, BOARD_HEIGHT - 1) * BOARD_WIDTH + Math.clamp(x, 0, BOARD_WIDTH - 1)];
    }

    /** A soft 4 px shadow inside the board frame. */
    private void innerShadow() {
        for (int y = 0; y < BOARD_HEIGHT; y++) for (int x = 0; x < BOARD_WIDTH; x++) {
            int e = Math.min(Math.min(x, y), Math.min(BOARD_WIDTH - 1 - x, BOARD_HEIGHT - 1 - y));
            if (e >= 4) continue;
            int index = y * BOARD_WIDTH + x;
            float amount = .5F * (1 - e / 4F);
            int p = pixels[index];
            pixels[index] = (p >>> 24) == 255 ? blend(p, 0xff041418, amount) : darken(p, amount);
        }
    }

    // ---------------------------------------------------------------- colour and noise helpers

    private static int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f)), g = Math.min(255, (int) (((c >> 8) & 255) * f)),
            b = Math.min(255, (int) ((c & 255) * f));
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    private static int multiply(int c, int r, int g, int b) {
        return 0xff000000 | (((c >> 16) & 255) * r / 255) << 16 | (((c >> 8) & 255) * g / 255) << 8 | (c & 255) * b / 255;
    }

    private static int blend(int c, int to, float a) {
        int r = (int) (((c >> 16) & 255) * (1 - a) + ((to >> 16) & 255) * a),
            g = (int) (((c >> 8) & 255) * (1 - a) + ((to >> 8) & 255) * a),
            b = (int) ((c & 255) * (1 - a) + (to & 255) * a);
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    /** Darkens an opaque pixel, or deepens the shadow laid over cleared (see-through) ground. */
    private static int darken(int c, float a) {
        if ((c >>> 24) == 255) return blend(c, 0xff000000, a);
        int alpha = c >>> 24;
        int next = Math.min(255, alpha + (int) ((255 - alpha) * a));
        return next << 24 | 0x041418;
    }

    private static long hash(long... values) {
        long v = 0;
        for (long x : values) v = (v * 1103515245L + x * 2654435761L + 12345L) & 0xffffffffL;
        return v;
    }

    private static float valueNoise(float x, float y, float scale, int seed) {
        int x0 = (int) Math.floor(x / scale), y0 = (int) Math.floor(y / scale);
        float fx = x / scale - x0, fy = y / scale - y0;
        float sx = fx * fx * (3 - 2 * fx), sy = fy * fy * (3 - 2 * fy);
        float a = hash(x0, y0, seed) % 1000 / 1000F, b = hash(x0 + 1, y0, seed) % 1000 / 1000F,
            c = hash(x0, y0 + 1, seed) % 1000 / 1000F, d = hash(x0 + 1, y0 + 1, seed) % 1000 / 1000F;
        return (a * (1 - sx) + b * sx) * (1 - sy) + (c * (1 - sx) + d * sx) * sy;
    }

    /** Fixed noise fields: they depend only on the pixel, so they are computed once. */
    private static final float[] HEIGHT_NOISE = new float[BOARD_WIDTH * BOARD_HEIGHT],
        MATERIAL_A = new float[BOARD_WIDTH * BOARD_HEIGHT],
        MATERIAL_B = new float[BOARD_WIDTH * BOARD_HEIGHT],
        ICE_STREAK = new float[BOARD_WIDTH * BOARD_HEIGHT];

    static {
        for (int y = 0; y < BOARD_HEIGHT; y++) for (int x = 0; x < BOARD_WIDTH; x++) {
            int i = y * BOARD_WIDTH + x;
            HEIGHT_NOISE[i] = valueNoise(x, y, 6, 11);
            MATERIAL_A[i] = valueNoise(x, y, 22, 31) * .7F + valueNoise(x, y, 9, 37) * .3F;
            MATERIAL_B[i] = valueNoise(x, y, 14, 41);
            ICE_STREAK[i] = valueNoise(x, y, 10, 5);
        }
    }

    // ---------------------------------------------------------------- overburden break

    private static TextureAtlasSprite materialSprite(String path) {
        return Minecraft.getInstance()
            .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
            .apply(ResourceLocation.withDefaultNamespace("block/" + path));
    }

    /** Adds one textured quad, splitting at native 16-pixel tile boundaries instead of stretching. */
    private static void tiledQuad(BufferBuilder vertices, org.joml.Matrix4f matrix, TextureAtlasSprite sprite,
            float x, float y, int texX, int texY, int width, int height, float shade, float alpha) {
        for (int oy = 0; oy < height; ) {
            int sy = Math.floorMod(texY + oy, 16),
                h = Math.min(height - oy, 16 - sy);
            for (int ox = 0; ox < width; ) {
                int sx = Math.floorMod(texX + ox, 16),
                    w = Math.min(width - ox, 16 - sx);
                float u0 = sprite.getU(sx / 16f),
                    u1 = sprite.getU((sx + w) / 16f),
                    v0 = sprite.getV(sy / 16f),
                    v1 = sprite.getV((sy + h) / 16f);
                float xx = x + ox,
                    yy = y + oy;
                vertices.addVertex(matrix, xx, yy, 0).setUv(u0, v0).setColor(shade, shade, shade, alpha);
                vertices.addVertex(matrix, xx, yy + h, 0).setUv(u0, v1).setColor(shade, shade, shade, alpha);
                vertices.addVertex(matrix, xx + w, yy + h, 0).setUv(u1, v1).setColor(shade, shade, shade, alpha);
                vertices.addVertex(matrix, xx + w, yy, 0).setUv(u1, v0).setColor(shade, shade, shade, alpha);
                ox += w;
            }
            oy += h;
        }
    }

    /**
     * The cleared overburden splits into irregular pieces, each a cluster of overlapping slabs, that drift apart from
     * the centre, fall and fade.
     */
    private static void renderLayerBreak(GuiGraphics g, ExcavationMenu menu, ExcavationEffects effects, int bx, int by,
            float partial) {
        int ticks = effects.layerBreakTicks();
        if (ticks <= 0 || menu.value(3) != 1 || menu.playerInventoryVisible()) return;
        float remaining = Math.max(0, ticks - partial),
            progress = (ExcavationEffects.LAYER_BREAK_TICKS - remaining) / ExcavationEffects.LAYER_BREAK_TICKS,
            alpha = remaining / ExcavationEffects.LAYER_BREAK_TICKS;
        var sprite = materialSprite(effects.brokenLayerMaterial());
        g.flush();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        var matrix = g.pose().last().pose();
        long seed = effects.layerBreakSeed();
        for (int piece = 0; piece < 30; piece++) {
            int cx = (int) (hash(seed, piece, 1) % BOARD_WIDTH), cy = (int) (hash(seed, piece, 2) % BOARD_HEIGHT);
            float dx = (cx - BOARD_WIDTH / 2F) / (BOARD_WIDTH / 2F), dy = (cy - BOARD_HEIGHT / 2F) / (BOARD_HEIGHT / 2F);
            float spin = (hash(seed, piece, 3) % 100) / 100F;
            float ox = dx * (2 + progress * (14 + spin * 10)), oy = dy * (2 + progress * 9) + progress * progress * (10 + spin * 8);
            float shade = .8F + spin * .2F;
            for (int slab = 0; slab < 3; slab++) {
                int w = 6 + (int) (hash(seed, piece, slab, 4) % 17), h = 5 + (int) (hash(seed, piece, slab, 5) % 12);
                int sx = cx + (int) (hash(seed, piece, slab, 6) % 13) - 6 - w / 2,
                    sy = cy + (int) (hash(seed, piece, slab, 7) % 11) - 5 - h / 2;
                tiledQuad(vertices, matrix, sprite, bx + sx + ox, by + sy + oy, sx, sy, w, h, shade, alpha);
            }
        }
        BufferUploader.drawWithShader(vertices.buildOrThrow());
        RenderSystem.disableBlend();
    }
}
