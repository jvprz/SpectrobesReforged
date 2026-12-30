package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The excavation table's hologram look, shared with the incubator: translucent panels, boxes, plates, tabs and icons
 * from {@code textures/gui/excavation/}, and the palette for text drawn on them.
 */
public final class ExcavationHolo {

    private ExcavationHolo() {}

    public static final int EDGE = 0xff65ffeb,
        HI = 0xffd6fff5,
        DARK = 0xff062e36,
        LIT = 0xff96cdc8,
        DIM = 0xff507d78,
        TEXT = 0xffd6fff5,
        AMBER = 0xffffc846,
        GOLD = 0xffffaa00;

    private static final ResourceLocation INVENTORY = texture("inventory"),
        DIG = texture("dig"),
        PARTS = texture("parts");

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/excavation/" + name + ".png");
    }

    private static void parts(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(PARTS, x, y, u, v, w, h, 256, 128);
    }

    /**
     * The panel of either view; its texture carries a 1 px glow outside the panel. The top edge is left out under the
     * selected tab ({@code gapX}, {@code gapWidth} in screen coordinates) so the tab opens into the panel.
     */
    public static void panel(GuiGraphics g, boolean inventory, int x, int y, int gapX, int gapWidth) {
        panel(g, inventory ? INVENTORY : DIG, inventory ? 266 : 356, inventory ? 200 : 288, x, y, gapX, gapWidth);
    }

    /** {@link #panel(GuiGraphics, boolean, int, int, int, int)} for another screen's panel texture of {@code w}x{@code h}. */
    public static void panel(GuiGraphics g, ResourceLocation texture, int w, int h, int x, int y, int gapX, int gapWidth) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int edge = 4;
        int gap0 = Math.clamp(gapX - (x - 1), 0, w), gap1 = Math.clamp(gapX + gapWidth - (x - 1), 0, w - 2);
        g.blit(texture, x - 1, y - 1 + edge, 0, edge, w, h - edge, w, h);
        if (gap0 > 0) g.blit(texture, x - 1, y - 1, 0, 0, gap0, edge, w, h);
        if (gap1 < w) g.blit(texture, x - 1 + gap1, y - 1, gap1, 0, w - gap1, edge, w, h);
    }

    /** A creative-style tab standing on the panel whose top edge is {@code panelTop}. */
    public static void tab(GuiGraphics g, int x, int panelTop, int width, boolean selected, boolean flushRight) {
        int w = Math.min(width, 120) + 2,
            v = 80,
            u = selected ? 0 : 124,
            h = selected ? 24 : 21,
            right = 21;
        parts(g, x - 1, panelTop - 21, u, v, w - right, h);
        if (!(selected && flushRight)) {
            parts(g, x - 1 + w - right, panelTop - 21, u + 122 - right, v, right, h);
            return;
        }
        // Flush with the panel's right edge: the panel draws that edge, so the sample's outer column stops at the top.
        parts(g, x - 1 + w - right, panelTop - 21, u + 122 - right, v, right, 21);
        parts(g, x - 1 + w - right, panelTop, u + 122 - right, v + 21, right - 1, h - 21);
    }

    /** A 24x24 participant or tool box. */
    public static void box(GuiGraphics g, int x, int y) {
        parts(g, x - 1, y - 1, 0, 0, 26, 26);
    }

    /** The amber 37x24 box of a pending join request: the face on the right, accept and reject on the left. */
    public static void requestBox(GuiGraphics g, int x, int y) {
        parts(g, x - 1, y - 1, 26, 0, 39, 26);
    }

    /** A 76x16 hologram plate: 0 normal, 1 hovered, 2 disabled. */
    public static void plate(GuiGraphics g, int x, int y, int state) {
        parts(g, x, y, 0, 26 + state * 16, 76, 16);
    }

    /** A hologram plate of any size, drawn the way the 76x16 plates are: 0 normal, 1 hovered, 2 disabled. */
    public static void plate(GuiGraphics g, int x, int y, int w, int h, int state) {
        int edge = state == 1 ? 0xffd6fff5 : state == 2 ? 0x5a65ffeb : 0xeb65ffeb,
            shine = state == 1 ? 0xdcbefaf5 : state == 2 ? 0x4696f0eb : 0xbe96f0eb,
            body = state == 1 ? 0xc828b9c3 : state == 2 ? 0x461896a0 : 0xa51896a0;
        g.fill(x + 1, y + 2, x + w - 1, y + h - 1, body);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, shine);
        g.renderOutline(x, y, w, h, edge);
    }

    /** A button drawn as a hologram plate, with the label fitted inside. */
    public static Button button(Font font, Component label, int x, int y, int w, int h, Button.OnPress action) {
        return new Button(x, y, w, h, label, action, narration -> narration.get()) {
            @Override
            protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
                RenderSystem.enableBlend();
                plate(g, getX(), getY(), width, height, !active ? 2 : isHoveredOrFocused() ? 1 : 0);
                fitted(g, font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, width - 4,
                    active ? TEXT : DIM);
            }
        };
    }

    public static void lock(GuiGraphics g, int x, int y, boolean open) {
        parts(g, x, y, open ? 80 : 88, 26, 7, 10);
    }

    /** The small outlined amber padlock on something only another player may use. */
    public static void padlock(GuiGraphics g, int x, int y) {
        parts(g, x, y, 96, 26, 9, 11);
    }

    public static void tick(GuiGraphics g, int x, int y) {
        parts(g, x, y, 108, 26, 7, 5);
    }

    public static void cross(GuiGraphics g, int x, int y) {
        parts(g, x, y, 116, 26, 5, 5);
    }

    public static void star(GuiGraphics g, int x, int y, boolean lost) {
        parts(g, x, y, lost ? 131 : 124, 26, 6, 6);
    }

    /** A 1 px rectangle outline. */
    public static void rim(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.renderOutline(x, y, w, h, color);
    }

    /** A sunken bar well: lit top and left edge, shadowed bottom and right, see-through inside. */
    public static void well(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0x8c062e36);
        g.fill(x, y, x + w, y + 1, 0xaf46cdd2);
        g.fill(x, y, x + 1, y + h, 0xaf46cdd2);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xc8083c44);
        g.fill(x + w - 1, y + 1, x + w, y + h, 0xc8083c44);
    }

    /** A meter fill inside a well, the way the incubator's bars glow. */
    public static void fill(GuiGraphics g, int x, int y, int w, int color) {
        if (w <= 0) return;
        g.fill(x, y, x + w, y + 3, color);
        g.fill(x, y, x + w, y + 1, 0xc865ffeb);
    }

    /** Hologram text: a dark drop shadow instead of the vanilla one. */
    public static void text(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        g.drawString(font, text, x + 1, y + 1, DARK, false);
        g.drawString(font, text, x, y, color, false);
    }

    public static void centered(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        text(g, font, text, cx - font.width(text) / 2, y, color);
    }

    /** Centred text squeezed to {@code maxWidth} when a translation runs long. */
    public static void fitted(GuiGraphics g, Font font, Component text, int cx, int y, int maxWidth, int color) {
        int width = font.width(text);
        if (width <= maxWidth) {
            centered(g, font, text, cx, y, color);
            return;
        }
        float scale = maxWidth / (float) width;
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(scale, scale, 1);
        text(g, font, text, -width / 2, 0, color);
        g.pose().popPose();
    }

    /** Multiplies a colour's alpha. */
    public static int alpha(int color, float factor) {
        return ((int) (((color >>> 24) & 255) * factor) << 24) | (color & 0xffffff);
    }
}
