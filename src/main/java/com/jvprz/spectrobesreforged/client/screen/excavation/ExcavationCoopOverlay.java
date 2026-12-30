package com.jvprz.spectrobesreforged.client.screen.excavation;

import static com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationBoardRenderer.BOARD_HEIGHT;
import static com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationBoardRenderer.BOARD_WIDTH;

import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMenu;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Other players' cursors on a shared table: only a crosshair in the player's colour, the same colour that frames their
 * face in the participants column and the tool they hold on the rail.
 */
public final class ExcavationCoopOverlay {

    private static final int[] COLORS = { 0xff7ee8e3, 0xffffbd75, 0xffce9fff, 0xff96ed9b, 0xffff90b4, 0xfff0e68a };

    private ExcavationCoopOverlay() {}

    /** A player's co-op colour, stable for the session. */
    public static int color(UUID player) {
        return COLORS[Math.floorMod(player.hashCode(), COLORS.length)];
    }

    /** Draws every cursor except the local player's, clipped to the board at ({@code bx}, {@code by}). */
    public static void render(GuiGraphics g, ExcavationMenu menu, UUID self, int bx, int by) {
        g.enableScissor(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT);
        for (var cursor : menu.coop()) {
            if (cursor.player().equals(self) || cursor.x() < 0 || cursor.y() < 0) continue;
            var point = menu.cursorPosition(cursor.player());
            int color = color(cursor.player()),
                x = bx + (int) Math.floor(point.x()),
                y = by + (int) Math.floor(point.y());
            g.pose().pushPose();
            // Keep the sub-pixel part of the smoothed position so remote cursors glide.
            g.pose().translate(point.x() - Math.floor(point.x()), point.y() - Math.floor(point.y()), 0);
            g.fill(x - 4, y, x - 1, y + 1, color);
            g.fill(x + 2, y, x + 5, y + 1, color);
            g.fill(x, y - 4, x + 1, y - 1, color);
            g.fill(x, y + 2, x + 1, y + 5, color);
            g.fill(x, y, x + 1, y + 1, color);
            g.pose().popPose();
        }
        g.disableScissor();
    }
}
