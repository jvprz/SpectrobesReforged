package com.jvprz.spectrobesreforged.client.screen.excavation;

import static com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationBoardRenderer.BOARD_HEIGHT;
import static com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationBoardRenderer.BOARD_WIDTH;

import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMenu;
import java.util.UUID;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Other players' cursors on a shared table: a colored crosshair, their active tool and their name. */
public final class ExcavationCoopOverlay {

    private static final int[] COLORS = { 0xff7ee8e3, 0xffffbd75, 0xffce9fff, 0xff96ed9b, 0xffff90b4, 0xfff0e68a };

    private ExcavationCoopOverlay() {}

    /** Draws every cursor except the local player's, clipped to the board at ({@code bx}, {@code by}). */
    public static void render(GuiGraphics g, Font font, ExcavationMenu menu, UUID self, int bx, int by) {
        g.enableScissor(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT);
        for (var cursor : menu.coop()) {
            if (cursor.player().equals(self) || cursor.x() < 0 || cursor.y() < 0) continue;
            var point = menu.cursorPosition(cursor.player());
            int color = COLORS[Math.floorMod(cursor.player().hashCode(), COLORS.length)],
                x = bx + (int) Math.floor(point.x()),
                y = by + (int) Math.floor(point.y());
            g.pose().pushPose();
            // Keep the sub-pixel part of the smoothed position so remote cursors glide.
            g.pose().translate(point.x() - Math.floor(point.x()), point.y() - Math.floor(point.y()), 0);
            g.fill(x - 4, y - 2, x + 5, y + 3, 0xdd10151c);
            g.fill(x - 2, y - 4, x + 3, y + 5, 0xdd10151c);
            g.fill(x - 3, y, x + 4, y + 1, color);
            g.fill(x, y - 3, x + 1, y + 4, color);
            if (cursor.using()) {
                g.renderOutline(x - 5, y - 5, 11, 11, color);
                g.pose().pushPose();
                g.pose().translate(x + 6, y + 4, 0);
                g.pose().scale(.5F, .5F, 1);
                ExcavationTools.drawIcon(g, cursor.tool(), 0, 0);
                g.pose().popPose();
            }
            int labelX = Math.clamp(x + 7, bx + 2, bx + BOARD_WIDTH - 82),
                labelY = Math.clamp(y - 12, by + 2, by + BOARD_HEIGHT - 10);
            String name = font.plainSubstrByWidth(cursor.name(), 78);
            g.fill(labelX - 1, labelY - 1, labelX + font.width(name) + 2, labelY + 9, 0xc010151c);
            g.drawString(font, name, labelX, labelY, color, false);
            g.pose().popPose();
        }
        g.disableScissor();
    }
}
