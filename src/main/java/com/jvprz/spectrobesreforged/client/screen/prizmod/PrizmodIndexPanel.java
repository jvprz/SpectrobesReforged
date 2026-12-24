package com.jvprz.spectrobesreforged.client.screen.prizmod;

import static com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodUi.text;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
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
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The species index, laid out like the original games' evolution chart: one row per evolution line, with the
 * Child, Adult and Evolved forms side by side, scrolled with the mouse wheel. Children the player has owned show
 * their portrait, name and the colors seen; Adult and Evolved forms stay as silhouettes until a later chapter.
 * Drawn as a modal inside the Prizmod screen, like the trade panel.
 */
public final class PrizmodIndexPanel {

    public static final int VARIANTS = 3;
    private static final ResourceLocation UNKNOWN_FORM =
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/prizmod/unknown_form.png");
    private static final int ROW_HEIGHT = 30, ROW_GAP = 3, BADGE = 24, CHILD_WIDTH = 116, FORM_WIDTH = 42, LINK = 14;
    private static final int TABLE_WIDTH = BADGE + 6 + CHILD_WIDTH + 2 * (LINK + FORM_WIDTH);
    private static final int HEADER = 62, FOOTER = 32, SCROLLBAR = 4;

    /**
     * One evolution line. {@code variants} is a bit mask of the child colors seen; 0 means undiscovered.
     * {@code adult} and {@code evolved} are the later forms' keys, empty where the data stops.
     */
    public record Row(String species, int number, String element, int variants, String adult, String evolved) {
        public Row(String species, int number, String element, int variants) {
            this(species, number, element, variants, "", "");
        }

        public boolean discovered() {
            return variants != 0;
        }

        public int colorsSeen() {
            return Integer.bitCount(variants & 0b111);
        }

        /** The line continues past the child; every line that has an adult also ends in an evolved form. */
        public boolean evolves() {
            return !adult.isEmpty();
        }
    }

    private enum Cell { CHILD, ADULT, EVOLVED }

    private final Runnable close;
    private final List<Button> buttons = new ArrayList<>();
    private int scroll, x, y, w, h, visible, builtWidth = -1, builtHeight = -1;
    private long builtRevision = -1;
    private List<Row> rows = List.of();

    public PrizmodIndexPanel(Runnable close) {
        this.close = close;
    }

    /** Every species from the game data, in number order, joined with the player's index. */
    public static List<Row> rows(Map<String, S2CGameData.IndexEntry> species, Map<String, Integer> discovered) {
        var result = new ArrayList<Row>();
        species.forEach((key, info) -> result.add(new Row(
            key, info.number(), info.element(), discovered.getOrDefault(key, 0) & 0b111, info.adult(), info.evolved()
        )));
        result.sort(Comparator.comparingInt(Row::number).thenComparing(Row::species));
        return result;
    }

    /** Rows that can be scrolled past: the list minus what fits on screen. */
    public static int maxScroll(int rows, int visible) {
        return Math.max(0, rows - Math.max(1, visible));
    }

    private void rebuild(int width, int height) {
        builtWidth = width;
        builtHeight = height;
        builtRevision = ClientPrizmodState.revision();
        rows = rows(SyncedGameData.index(), ClientPrizmodState.index());
        w = Math.min(TABLE_WIDTH + 28, width - 16);
        int wanted = HEADER + FOOTER + 6 * (ROW_HEIGHT + ROW_GAP);
        h = Math.min(Math.max(wanted, HEADER + FOOTER + ROW_HEIGHT), height - 16);
        visible = Math.max(1, (h - HEADER - FOOTER) / (ROW_HEIGHT + ROW_GAP));
        scroll = Math.clamp(scroll, 0, maxScroll(rows.size(), visible));
        x = (width - w) / 2;
        y = (height - h) / 2;
        var font = Minecraft.getInstance().font;
        buttons.clear();
        buttons.add(DeviceUi.button(font, text("back"), x + 8, y + h - 26, 90, 18, b -> close.run()));
    }

    public void close() {
        close.run();
    }

    public boolean mouseClicked(double mx, double my, int button) {
        for (var b : buttons) if (b.mouseClicked(mx, my, button)) return true;
        return true;
    }

    public boolean mouseScrolled(double vertical) {
        if (vertical != 0) scroll = Math.clamp(scroll + (vertical < 0 ? 1 : -1), 0, maxScroll(rows.size(), visible));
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

    private int tableX() {
        return x + (w - SCROLLBAR - 4 - TABLE_WIDTH) / 2;
    }

    private int childX() {
        return tableX() + BADGE + 6;
    }

    private int formX(Cell cell) {
        int adult = childX() + CHILD_WIDTH + LINK;
        return cell == Cell.ADULT ? adult : adult + FORM_WIDTH + LINK;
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
            y + 32,
            0xffa6c1cd
        );
        int labelY = y + HEADER - 13;
        g.drawCenteredString(font, Component.translatable("spectrobe.stage.child"), childX() + CHILD_WIDTH / 2, labelY, 0xffd0eee4);
        g.drawCenteredString(font, Component.translatable("spectrobe.stage.adult"), formX(Cell.ADULT) + FORM_WIDTH / 2, labelY, 0xff8fa6b2);
        g.drawCenteredString(font, Component.translatable("spectrobe.stage.evolved"), formX(Cell.EVOLVED) + FORM_WIDTH / 2, labelY, 0xff8fa6b2);

        Row hoveredRow = null;
        Cell hoveredCell = null;
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            int index = scroll + i;
            var row = rows.get(index);
            int ry = y + HEADER + i * (ROW_HEIGHT + ROW_GAP);
            Cell hit = hit(row, mx, my, ry);
            if (hit != null) {
                hoveredRow = row;
                hoveredCell = hit;
            }
            drawRow(g, row, index + 1, ry, hit);
        }
        if (rows.isEmpty()) g.drawCenteredString(font, text("index_loading"), x + w / 2, y + h / 2, 0xffb7ced0);
        drawScrollbar(g);
        for (var b : buttons) b.render(g, mx, my, partial);
        if (hoveredRow != null) tooltip(g, hoveredRow, hoveredCell, mx, my);
    }

    private Cell hit(Row row, int mx, int my, int ry) {
        if (my < ry || my >= ry + ROW_HEIGHT) return null;
        if (mx >= childX() && mx < childX() + CHILD_WIDTH) return Cell.CHILD;
        if (!row.evolves()) return null;
        for (var cell : new Cell[] { Cell.ADULT, Cell.EVOLVED })
            if (mx >= formX(cell) && mx < formX(cell) + FORM_WIDTH) return cell;
        return null;
    }

    private void drawRow(GuiGraphics g, Row row, int line, int ry, Cell hover) {
        var font = Minecraft.getInstance().font;
        int color = elementColor(row.element());
        int tx = tableX();
        // The line number badge, and the rail that links the forms of one line.
        g.fill(tx, ry + 3, tx + BADGE, ry + ROW_HEIGHT - 3, 0xff23505a);
        g.renderOutline(tx, ry + 3, BADGE, ROW_HEIGHT - 6, 0xff3d8a8f);
        g.drawCenteredString(font, Integer.toString(line), tx + BADGE / 2, ry + ROW_HEIGHT / 2 - 4, 0xffd8fff4);
        if (row.evolves()) g.fill(childX() + CHILD_WIDTH, ry + ROW_HEIGHT / 2 - 2, formX(Cell.EVOLVED), ry + ROW_HEIGHT / 2 + 2, 0xff1d3f66);

        int cx = childX();
        int edge = row.discovered() ? color : 0xff2f4049;
        g.fill(cx, ry, cx + CHILD_WIDTH, ry + ROW_HEIGHT, hover == Cell.CHILD ? 0xff2a4350 : 0xff1c2a34);
        g.renderOutline(cx, ry, CHILD_WIDTH, ROW_HEIGHT, hover == Cell.CHILD ? DeviceUi.ACCENT : edge);
        var icon = SpectrobeIcons.icon(row.species(), 0);
        if (!row.discovered()) g.setColor(0.08F, 0.12F, 0.15F, 1F); // Undiscovered: a dark silhouette of the portrait.
        g.blit(icon, cx + 5, ry + 6, 0, 0, 18, 18, 18, 18);
        g.setColor(1F, 1F, 1F, 1F);
        Component name = row.discovered() ? SpectrobeNames.name(row.species(), false) : Component.literal("???");
        g.drawString(font, font.plainSubstrByWidth(name.getString(), CHILD_WIDTH - 32), cx + 28, ry + 5, row.discovered() ? 0xffe1f0f5 : 0xff6f828c, false);
        for (int v = 0; v < VARIANTS; v++) {
            int dx = cx + 28 + v * 9, dy = ry + 18;
            boolean seen = (row.variants() & (1 << v)) != 0;
            g.fill(dx, dy, dx + 6, dy + 6, seen ? 0xffffd270 : 0xff0e1b24);
            if (!seen) g.renderOutline(dx, dy, 6, 6, 0xff3a4d58);
        }
        if (row.colorsSeen() == VARIANTS) g.drawString(font, "★", cx + CHILD_WIDTH - 11, ry + 17, 0xffffd270, false);

        if (row.evolves()) {
            lockedForm(g, formX(Cell.ADULT), ry, color, hover == Cell.ADULT);
            lockedForm(g, formX(Cell.EVOLVED), ry, color, hover == Cell.EVOLVED);
        }
    }

    /** A form from a later chapter: a silhouette in its property's color, never its real portrait. */
    private static void lockedForm(GuiGraphics g, int fx, int ry, int color, boolean hover) {
        g.fill(fx, ry, fx + FORM_WIDTH, ry + ROW_HEIGHT, hover ? 0xff223846 : 0xff121d26);
        g.renderOutline(fx, ry, FORM_WIDTH, ROW_HEIGHT, hover ? DeviceUi.ACCENT : 0xff2a6f78);
        float r = (color >> 16 & 0xff) / 255F, gr = (color >> 8 & 0xff) / 255F, b = (color & 0xff) / 255F;
        g.setColor(r * 0.55F, gr * 0.55F, b * 0.55F, 1F);
        g.blit(UNKNOWN_FORM, fx + (FORM_WIDTH - 24) / 2, ry + (ROW_HEIGHT - 24) / 2, 0, 0, 24, 24, 24, 24);
        g.setColor(1F, 1F, 1F, 1F);
    }

    private void drawScrollbar(GuiGraphics g) {
        int max = maxScroll(rows.size(), visible);
        if (max == 0) return;
        int top = y + HEADER, bottom = top + visible * (ROW_HEIGHT + ROW_GAP) - ROW_GAP, sx = x + w - 10;
        g.fill(sx, top, sx + SCROLLBAR, bottom, 0xff0e1b24);
        int track = bottom - top, thumb = Math.max(12, track * visible / rows.size());
        int ty = top + (track - thumb) * scroll / max;
        g.fill(sx, ty, sx + SCROLLBAR, ty + thumb, 0xff3d8a8f);
    }

    private static void tooltip(GuiGraphics g, Row row, Cell cell, int mx, int my) {
        var font = Minecraft.getInstance().font;
        var lines = new ArrayList<Component>();
        switch (cell) {
            case CHILD -> {
                lines.add(row.discovered() ? SpectrobeNames.name(row.species(), false) : Component.literal("???"));
                lines.add(Component.translatable("tooltip.spectrobesreforged.type." + row.element()));
                lines.add(row.discovered() ? text("index_colors", row.colorsSeen(), VARIANTS) : text("index_undiscovered"));
                if (row.colorsSeen() == VARIANTS) lines.add(text("index_all_colors"));
            }
            case ADULT -> {
                lines.add(Component.literal("???"));
                lines.add(text("index_next_chapter"));
            }
            case EVOLVED -> {
                lines.add(Component.literal("???"));
                lines.add(text("index_later"));
            }
        }
        g.renderTooltip(font, lines, Optional.empty(), mx, my);
    }
}
