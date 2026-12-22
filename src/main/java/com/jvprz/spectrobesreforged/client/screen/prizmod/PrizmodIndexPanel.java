package com.jvprz.spectrobesreforged.client.screen.prizmod;

import static com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodUi.text;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.S2CGameData;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * The species index: every species the server knows, in number order. Species the player has owned
 * show their portrait, name and which of the three colors they have seen; the rest stay as a
 * silhouette. Drawn as a modal inside the Prizmod screen, like the trade panel.
 */
public final class PrizmodIndexPanel {

    public static final int VARIANTS = 3;
    private static final int COLUMNS = 6, ROWS = 4, PER_PAGE = COLUMNS * ROWS;
    private static final int CARD_WIDTH = 64, CARD_HEIGHT = 48, GAP = 4;

    /** One listed species. {@code variants} is a bit mask of the colors seen; 0 means undiscovered. */
    public record Row(String species, int number, String element, int variants) {
        public boolean discovered() {
            return variants != 0;
        }

        public int colorsSeen() {
            return Integer.bitCount(variants & 0b111);
        }
    }

    private final Runnable close;
    private final List<Button> buttons = new ArrayList<>();
    private int page, x, y, w, h, builtWidth = -1, builtHeight = -1;
    private long builtRevision = -1;
    private List<Row> rows = List.of();

    public PrizmodIndexPanel(Runnable close) {
        this.close = close;
    }

    /** Every species from the game data, in number order, joined with the player's index. */
    public static List<Row> rows(Map<String, S2CGameData.IndexEntry> species, Map<String, Integer> discovered) {
        var result = new ArrayList<Row>();
        species.forEach((key, info) -> result.add(new Row(key, info.number(), info.element(), discovered.getOrDefault(key, 0) & 0b111)));
        result.sort(Comparator.comparingInt(Row::number).thenComparing(Row::species));
        return result;
    }

    private int pages() {
        return Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE);
    }

    private void rebuild(int width, int height) {
        builtWidth = width;
        builtHeight = height;
        builtRevision = ClientPrizmodState.revision();
        rows = rows(SyncedGameData.index(), ClientPrizmodState.index());
        page = Math.min(page, pages() - 1);
        w = Math.min(COLUMNS * (CARD_WIDTH + GAP) + 24, width - 16);
        h = Math.min(ROWS * (CARD_HEIGHT + GAP) + 86, height - 16);
        x = (width - w) / 2;
        y = (height - h) / 2;
        var font = Minecraft.getInstance().font;
        buttons.clear();
        buttons.add(DeviceUi.button(font, text("back"), x + 8, y + h - 26, 90, 18, b -> close.run()));
        var previous = DeviceUi.button(font, text("previous"), x + w - 98, y + h - 26, 44, 18, b -> turn(-1));
        var next = DeviceUi.button(font, text("next"), x + w - 52, y + h - 26, 44, 18, b -> turn(1));
        previous.active = page > 0;
        next.active = page < pages() - 1;
        buttons.add(previous);
        buttons.add(next);
    }

    private void turn(int direction) {
        page = Math.clamp(page + direction, 0, pages() - 1);
        builtWidth = -1; // Rebuild the buttons so their active state follows the page.
    }

    public void close() {
        close.run();
    }

    public boolean mouseClicked(double mx, double my, int button) {
        for (var b : buttons) if (b.mouseClicked(mx, my, button)) return true;
        return true;
    }

    public boolean mouseScrolled(double vertical) {
        if (vertical != 0) turn(vertical < 0 ? 1 : -1);
        return true;
    }

    private static int elementColor(String element) {
        return switch (element) {
            case "corona" -> 0xffe0795a;
            case "aurora" -> 0xff4fbf7d;
            case "flash" -> 0xff8f86e8;
            default -> 0xff536e72;
        };
    }

    public void render(GuiGraphics g, int width, int height, int mx, int my, float partial) {
        if (builtWidth != width || builtHeight != height || builtRevision != ClientPrizmodState.revision()) rebuild(width, height);
        var font = Minecraft.getInstance().font;
        g.fill(0, 0, width, height, 0xb0081017);
        DeviceUi.frame(g, x, y, w, h);
        g.fill(x + 5, y + 5, x + w - 5, y + 28, 0xff30434a);
        g.drawCenteredString(font, text("index_title"), x + w / 2, y + 12, 0xffd0eee4);
        long discovered = rows.stream().filter(Row::discovered).count();
        int colors = rows.stream().mapToInt(Row::colorsSeen).sum();
        g.drawCenteredString(
            font,
            text("index_progress", discovered, rows.size(), colors, rows.size() * VARIANTS),
            x + w / 2,
            y + 34,
            0xffa6c1cd
        );
        int gridX = x + (w - (COLUMNS * (CARD_WIDTH + GAP) - GAP)) / 2, gridY = y + 48;
        Row hovered = null;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < rows.size(); i++) {
            var row = rows.get(page * PER_PAGE + i);
            int cx = gridX + (i % COLUMNS) * (CARD_WIDTH + GAP), cy = gridY + (i / COLUMNS) * (CARD_HEIGHT + GAP);
            boolean hover = mx >= cx && mx < cx + CARD_WIDTH && my >= cy && my < cy + CARD_HEIGHT;
            if (hover) hovered = row;
            card(g, row, cx, cy, hover);
        }
        if (rows.isEmpty()) g.drawCenteredString(font, text("index_loading"), x + w / 2, y + h / 2, 0xffb7ced0);
        g.drawCenteredString(font, text("page", page + 1, pages()), x + w / 2, y + h - 21, 0xff9eb6c5);
        for (var b : buttons) b.render(g, mx, my, partial);
        if (hovered != null) tooltip(g, hovered, mx, my);
    }

    private void card(GuiGraphics g, Row row, int cx, int cy, boolean hover) {
        var font = Minecraft.getInstance().font;
        int edge = row.discovered() ? elementColor(row.element()) : 0xff2f4049;
        g.fill(cx, cy, cx + CARD_WIDTH, cy + CARD_HEIGHT, hover ? 0xff2a4350 : 0xff1c2a34);
        g.renderOutline(cx, cy, CARD_WIDTH, CARD_HEIGHT, hover ? DeviceUi.ACCENT : edge);
        g.drawString(font, String.format(java.util.Locale.ROOT, "%03d", row.number()), cx + 4, cy + 4, 0xff7f97a4, false);
        var icon = SpectrobeIcons.icon(row.species(), 0);
        if (row.discovered()) g.blit(icon, cx + CARD_WIDTH - 22, cy + 4, 0, 0, 18, 18, 18, 18);
        else {
            // Undiscovered species keep a dark silhouette of their portrait.
            g.setColor(0.08F, 0.12F, 0.15F, 1F);
            g.blit(icon, cx + CARD_WIDTH - 22, cy + 4, 0, 0, 18, 18, 18, 18);
            g.setColor(1F, 1F, 1F, 1F);
        }
        Component name = row.discovered() ? SpectrobeNames.name(row.species(), false) : Component.literal("???");
        g.drawString(font, font.plainSubstrByWidth(name.getString(), CARD_WIDTH - 8), cx + 4, cy + 26, row.discovered() ? 0xffe1f0f5 : 0xff6f828c, false);
        for (int v = 0; v < VARIANTS; v++) {
            int dx = cx + 4 + v * 9, dy = cy + 38;
            boolean seen = (row.variants() & (1 << v)) != 0;
            g.fill(dx, dy, dx + 6, dy + 6, seen ? 0xffffd270 : 0xff0e1b24);
            if (!seen) g.renderOutline(dx, dy, 6, 6, 0xff3a4d58);
        }
    }

    private static void tooltip(GuiGraphics g, Row row, int mx, int my) {
        var font = Minecraft.getInstance().font;
        var lines = new ArrayList<Component>();
        lines.add(row.discovered() ? SpectrobeNames.name(row.species(), false) : Component.literal("???"));
        lines.add(Component.translatable("tooltip.spectrobesreforged.type." + row.element()));
        lines.add(row.discovered() ? text("index_colors", row.colorsSeen(), VARIANTS) : text("index_undiscovered"));
        g.renderTooltip(font, lines, java.util.Optional.empty(), mx, my);
    }
}
