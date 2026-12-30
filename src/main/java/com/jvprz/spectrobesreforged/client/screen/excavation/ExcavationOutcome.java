package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMenu;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The excavation screen's readouts: the medal, the integrity colour, the progress and time labels, and the card shown
 * over the board when there is no specimen, it broke, or it was collected.
 */
public final class ExcavationOutcome {

    /** Seconds a dig may take and still earn the perfect medal (same rule as ExcavationPuzzle.crowned()). */
    public static final int MEDAL_SECONDS = 60;

    private int shownPercent = -1, shownSeconds = -1;
    private Component percentText, timeText;

    /** 0 = still possible, 1 = earned, 2 = lost for this specimen. */
    public static int medalState(ExcavationMenu menu) {
        if (menu.value(16) == 1) return 1;
        boolean possible = menu.value(1) == 100 && menu.value(2) < MEDAL_SECONDS && menu.value(15) == 0
            && menu.value(3) == 1;
        return possible ? 0 : 2;
    }

    public static int integrityColor(int value) {
        return value > 60 ? 0xff70d6ae : value > 30 ? 0xffe0bb61 : 0xffdf625a;
    }

    /** Progress as "042%"; formatted only when the value changes, not every frame. */
    public Component percentLabel(int percent) {
        if (percent != shownPercent) {
            shownPercent = percent;
            percentText = Component.literal(String.format(Locale.ROOT, "%03d%%", percent));
        }
        return percentText;
    }

    /** Elapsed time as "mm:ss"; formatted only when the value changes, not every frame. */
    public Component timeLabel(int seconds) {
        if (seconds != shownSeconds) {
            shownSeconds = seconds;
            timeText = Component.literal(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60));
        }
        return timeText;
    }

    /** The card over the board when no specimen is being dug: insert one, it broke, or it was collected. */
    public void render(GuiGraphics g, Font font, ExcavationMenu menu, int bx, int by, int width, int height) {
        if (menu.value(3) == 1 || menu.playerInventoryVisible()) return;
        int status = menu.value(3),
            cx = bx + width / 2;
        String title = status == 2 ? "broken" : status == 3 ? "finished" : "insert";
        String hint = status == 2 ? "lost_hint" : status == 3 ? "collected_hint" : "inventory_hint";
        var lines = font.split(ExcavationTools.text(hint), Math.min(width - 32, 180));
        int cardHeight = 34 + lines.size() * 10 + (status == 3 ? 26 : 0);
        int top = by + (height - cardHeight) / 2;
        g.fill(bx + 6, top, bx + width - 6, top + cardHeight, 0xff17262e);
        g.renderOutline(bx + 6, top, width - 12, cardHeight, 0xff405b62);
        g.drawCenteredString(font, ExcavationTools.text(title), cx, top + 9, status == 2 ? 0xffffa096 : 0xffb7e5d2);
        for (int i = 0; i < lines.size(); i++) {
            g.drawCenteredString(font, lines.get(i), cx, top + 24 + i * 10, 0xffc6d1d3);
        }
        if (status == 3) {
            var xp = ExcavationTools.text("xp_award", menu.value(14));
            g.drawCenteredString(font, font.plainSubstrByWidth(xp.getString(), width - 24), cx, top + 26 + lines.size() * 10, 0xffa7df92);
            var summary = ExcavationTools.text("summary", menu.value(1), timeLabel(menu.value(2)).getString());
            g.drawCenteredString(font, font.plainSubstrByWidth(summary.getString(), width - 24), cx,
                top + 38 + lines.size() * 10, 0xffc6d1d3);
        }
    }
}
