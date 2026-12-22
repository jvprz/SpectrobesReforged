package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Everything drawn inside the excavation board: the buried specimen, the terrain materials (batched
 * from the block atlas so resource packs and animated fluids apply), cell edges, dust, the scanner
 * highlight, gas, the breaking overburden layer and chips. Coordinates are screen-absolute.
 */
public final class ExcavationBoardRenderer {

    public static final int CELL = ExcavationPuzzle.CELL_PIXELS,
        COLUMNS = ExcavationPuzzle.WIDTH,
        ROWS = ExcavationPuzzle.HEIGHT,
        BOARD_WIDTH = COLUMNS * CELL,
        BOARD_HEIGHT = ROWS * CELL;
    private static final int SPRITE_SIZE = ExcavationPuzzle.LEGACY_WIDTH * CELL;

    private String framedSpecimen;
    private int framedRotation = -1;
    private long framedRevision = -1;
    private SpecimenFraming specimenFraming;
    /** Specimen texture and mask key for the item id last drawn; resolved once, not every frame. */
    private int specimenItem = -1;
    private ResourceLocation specimenTexture;
    private String specimenKey;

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
        renderMaterials(g, menu, bx, by);
        if (status == 1 && menu.value(9) == 0) renderCells(g, menu, bx, by, scanning);
        if (status == 1 && menu.value(7) > 25) {
            int alpha = Math.min(130, menu.value(7));
            g.fill(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT, (alpha << 24) | 0x9e967b);
        }
        if (!ClientConfig.reducedMotion()) renderLayerBreak(g, menu, effects, bx, by, partial);
        for (var c : effects.chips()) g.fill(bx + (int) c.x, by + (int) c.y, bx + (int) c.x + 2, by + (int) c.y + 2, c.color);
        g.disableScissor();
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

    private static TextureAtlasSprite materialSprite(String path) {
        return Minecraft.getInstance()
            .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
            .apply(ResourceLocation.withDefaultNamespace("block/" + path));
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

    /** Adds one textured quad, splitting at native 16-pixel tile boundaries instead of stretching. */
    private static void tiledQuad(BufferBuilder vertices, org.joml.Matrix4f matrix, TextureAtlasSprite sprite,
            float x, float y, int texX, int texY, int width, int height, float shade, float alpha) {
        for (int oy = 0; oy < height; ) {
            int sy = (texY + oy) % 16,
                h = Math.min(height - oy, 16 - sy);
            for (int ox = 0; ox < width; ) {
                int sx = (texX + ox) % 16,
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

    private static BufferBuilder beginAtlasQuads(GuiGraphics g) {
        g.flush();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    /** Batch the atlas quads; vanilla materials retain resource-pack textures and animated fluids. */
    private void renderMaterials(GuiGraphics g, ExcavationMenu menu, int bx, int by) {
        if (menu.value(3) != 1) return;
        TextureAtlasSprite stone = materialSprite(ExcavationProfile.rockTexture(menu.value(18))),
            dirt = materialSprite("dirt"),
            openingSprite = materialSprite(ExcavationProfile.openingTexture(menu.value(9), menu.value(10), menu.value(18))),
            cover = materialSprite(coverTexture(menu.value(10), menu.value(18)));
        boolean opening = menu.value(9) > 0;
        var vertices = beginAtlasQuads(g);
        var matrix = g.pose().last().pose();
        for (int i = 0; i < ExcavationPuzzle.CELLS; i++) {
            int cell = menu.cell(i),
                depth = cell & 7;
            boolean covered = !opening && (cell & ExcavationPuzzle.COVER) != 0;
            if (!opening && !covered && depth == 0) continue;
            var sprite = opening ? openingSprite : covered ? cover : depth == 1 ? dirt : stone;
            float shade = covered
                ? Math.min(1f, .82f + .06f * ExcavationPuzzle.coverLayers(cell))
                : opening || depth == 1
                  ? 1f
                  : depth == 2
                    ? .86f
                    : .94f;
            int px = (i % COLUMNS) * CELL,
                py = (i / COLUMNS) * CELL;
            tiledQuad(vertices, matrix, sprite, bx + px, by + py, px, py, CELL, CELL, shade, 1f);
        }
        var mesh = vertices.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.disableBlend();
    }

    /** Light top and dark right edges between depths, dust grains and the scanner highlight. */
    private static void renderCells(GuiGraphics g, ExcavationMenu menu, int bx, int by, boolean scanning) {
        for (int i = 0; i < ExcavationPuzzle.CELLS; i++) {
            int value = menu.cell(i),
                depth = value & 7,
                xx = bx + (i % COLUMNS) * CELL,
                yy = by + (i / COLUMNS) * CELL;
            boolean covered = (value & ExcavationPuzzle.COVER) != 0;
            if (!covered && depth > 0) {
                if (i < COLUMNS || (menu.cell(i - COLUMNS) & 7) < depth) g.fill(xx, yy, xx + CELL, yy + 1, 0x55ffffff);
                if (i % COLUMNS == COLUMNS - 1 || (menu.cell(i + 1) & 7) < depth)
                    g.fill(xx + CELL - 1, yy, xx + CELL, yy + CELL, 0x77000000);
            }
            if ((value & ExcavationPuzzle.DUST) != 0 && !covered) {
                // Pale loose deposits, with holes and separate grains, contrast with solid dirt/stone.
                if (depth == 0) g.fill(xx, yy, xx + CELL, yy + CELL, 0x88e7dbb1);
                int offset = (i * 13) % 3;
                g.fill(xx + offset, yy + 1, xx + offset + 2, yy + 3, 0xffeee3bd);
                g.fill(xx + 3, yy + 3, xx + 5, yy + 5, 0xffc7b586);
                g.fill(xx + 1, yy + 4, xx + 2, yy + 5, 0xfff7edd1);
            }
            if (scanning && (value & ExcavationPuzzle.FOSSIL) != 0) g.fill(xx, yy, xx + CELL, yy + CELL, 0x804ccfdd);
        }
    }

    /** The cleared overburden layer splits into 16 tiles that drift apart and fade. */
    private static void renderLayerBreak(GuiGraphics g, ExcavationMenu menu, ExcavationEffects effects, int bx, int by,
            float partial) {
        int ticks = effects.layerBreakTicks();
        if (ticks <= 0 || menu.value(3) != 1 || menu.playerInventoryVisible()) return;
        float remaining = Math.max(0, ticks - partial),
            progress = (12 - remaining) / 12f,
            alpha = remaining / 12f;
        var sprite = materialSprite(effects.brokenLayerMaterial());
        var vertices = beginAtlasQuads(g);
        var matrix = g.pose().last().pose();
        int tileWidth = (BOARD_WIDTH + 3) / 4;
        int tileHeight = BOARD_HEIGHT / 4;
        for (int row = 0; row < 4; row++) for (int col = 0; col < 4; col++) {
            float shiftX = (col - 1.5f) * (2 + progress * 18),
                shiftY = (row - 1.5f) * (2 + progress * 12) + progress * progress * 12;
            int width = Math.min(tileWidth, BOARD_WIDTH - col * tileWidth);
            tiledQuad(vertices, matrix, sprite, bx + col * tileWidth + shiftX, by + row * tileHeight + shiftY,
                col * tileWidth, row * tileHeight, width, tileHeight, 1f, alpha);
        }
        BufferUploader.drawWithShader(vertices.buildOrThrow());
        RenderSystem.disableBlend();
    }
}
