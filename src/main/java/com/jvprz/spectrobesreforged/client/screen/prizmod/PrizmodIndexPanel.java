package com.jvprz.spectrobesreforged.client.screen.prizmod;

import static com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodUi.text;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationHolo;
import com.jvprz.spectrobesreforged.client.ui.UiSounds;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.S2CGameData;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The species index tab, drawn inside the Prizmod panel: one group per evolution line with a card for each form
 * (Child, Adult, Evolved). A card shows the form's portrait, its name and one button per color seen.
 */
public final class PrizmodIndexPanel {

    public static final int VARIANTS = 3;
    private static final ResourceLocation UNKNOWN_FORM =
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/prizmod/unknown_form.png");
    /** The list well inside the panel, and the cards of one line. */
    private static final int LIST_X = 10, LIST_Y = 22, LIST_W = 346, LIST_H = 198;
    private static final int LINE = 97, CARD_W = 100, CARD_H = 80, ARROW = 14, CARDS_X = 14, HEADER = 11;
    private static final int SWATCH_W = 12, SWATCH_H = 10, SWATCH_STEP = 16;
    /** Whole lines that fit in the list at once. */
    private static final int VISIBLE = LIST_H / LINE;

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

    private enum Stage { CHILD, ADULT, EVOLVED }

    /** A form on a card: playable forms are discovered by owning one, the others are not in the mod yet. */
    private record Form(String key, Stage stage, String element, boolean playable, int variants) {
        boolean discovered() {
            return playable && variants != 0;
        }
    }

    private final Runnable close;
    private final Map<String, Integer> chosenColor = new HashMap<>();
    private static final Map<ResourceLocation, Integer> SWATCHES = new HashMap<>();
    private int scroll, left, top;
    private long builtRevision = -1;
    private Map<String, S2CGameData.IndexEntry> index = Map.of();
    private Map<String, Integer> discovered = Map.of();
    private List<Row> rows = List.of();
    /** The form whose sheet is open over the list, or null while the list shows. */
    private Form sheet;
    private Row sheetRow;
    private final PrizmodPreview preview = new PrizmodPreview();
    /** Shared scale for every stat bar, so bars compare across species. */
    private static final int STAT_SCALE = 250;

    public PrizmodIndexPanel(Runnable close) {
        this.close = close;
    }

    /**
     * Every evolution line from the game data, in number order, joined with the player's index. Playable adults are
     * part of their child's line, not lines of their own.
     */
    public static List<Row> rows(Map<String, S2CGameData.IndexEntry> species, Map<String, Integer> discovered) {
        var adults = new HashSet<String>();
        species.values().forEach(info -> adults.add(info.adult()));
        var result = new ArrayList<Row>();
        species.forEach((key, info) -> {
            if (!adults.contains(key)) result.add(new Row(
                key, info.number(), info.element(), discovered.getOrDefault(key, 0) & 0b111, info.adult(), info.evolved()
            ));
        });
        result.sort(Comparator.comparingInt(Row::number).thenComparing(Row::species));
        return result;
    }

    /** Lines that can be scrolled past: the list minus what fits on screen. */
    public static int maxScroll(int rows, int visible) {
        return Math.max(0, rows - Math.max(1, visible));
    }

    private void refresh() {
        if (builtRevision == ClientPrizmodState.revision() && !rows.isEmpty()) return;
        builtRevision = ClientPrizmodState.revision();
        index = SyncedGameData.index();
        discovered = ClientPrizmodState.index();
        rows = rows(index, discovered);
        scroll = Math.clamp(scroll, 0, maxScroll(rows.size(), VISIBLE));
    }

    /** Esc on a sheet goes back to the list; on the list it closes the index. */
    public void close() {
        if (sheet != null) closeSheet();
        else close.run();
    }

    private void closeSheet() {
        sheet = null;
        sheetRow = null;
        preview.clear();
    }

    /** "Species a/b · Colors c/d" for the panel's title row; adults count as species of their own. */
    public Component progress() {
        refresh();
        int species = 0, found = 0, colors = 0;
        for (var key : index.keySet()) {
            species++;
            int seen = discovered.getOrDefault(key, 0) & 0b111;
            if (seen != 0) found++;
            colors += Integer.bitCount(seen);
        }
        return text("index_progress", found, species, colors, species * VARIANTS);
    }

    private Form form(Row row, Stage stage) {
        String key = switch (stage) {
            case CHILD -> row.species();
            case ADULT -> row.adult();
            case EVOLVED -> row.evolved();
        };
        return new Form(key, stage, row.element(), index.containsKey(key), discovered.getOrDefault(key, 0) & 0b111);
    }

    private int cardX(Stage stage) {
        return left + CARDS_X + stage.ordinal() * (CARD_W + ARROW);
    }

    private int lineY(int visibleLine) {
        return top + LIST_Y + 3 + visibleLine * LINE;
    }

    private int chosen(Form form) {
        int color = chosenColor.getOrDefault(form.key(), -1);
        if (color >= 0 && (form.variants() & (1 << color)) != 0) return color;
        return Integer.numberOfTrailingZeros(Math.max(1, form.variants()));
    }

    // ---------------------------------------------------------------- input

    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return true;
        if (sheet != null) return sheetClicked(mx, my);
        for (int i = 0; i < VISIBLE && scroll + i < rows.size(); i++) {
            var row = rows.get(scroll + i);
            int cy = lineY(i) + HEADER;
            for (var stage : Stage.values()) {
                if (stage != Stage.CHILD && !row.evolves()) break;
                var form = form(row, stage);
                if (!form.discovered()) continue;
                for (int v = 0; v < VARIANTS; v++) {
                    int sx = swatchX(stage, v);
                    if ((form.variants() & (1 << v)) != 0 && mx >= sx && mx < sx + SWATCH_W && my >= cy + 62 && my < cy + 62 + SWATCH_H) {
                        chosenColor.put(form.key(), v);
                        UiSounds.play("prizmod.page", .7F);
                        return true;
                    }
                }
                int x = cardX(stage);
                if (mx >= x && mx < x + CARD_W && my >= cy && my < cy + CARD_H) {
                    sheet = form;
                    sheetRow = row;
                    UiSounds.play("prizmod.page", 1F);
                    return true;
                }
            }
        }
        return true;
    }

    public boolean mouseScrolled(double vertical) {
        if (sheet != null) return true;
        if (vertical != 0) scroll = Math.clamp(scroll + (vertical < 0 ? 1 : -1), 0, maxScroll(rows.size(), VISIBLE));
        return true;
    }

    private int swatchX(Stage stage, int variant) {
        return cardX(stage) + CARD_W / 2 - 22 + variant * SWATCH_STEP;
    }

    // ---------------------------------------------------------------- drawing

    /** Draws the list; {@code left} and {@code top} are the Prizmod panel's corner. */
    public void render(GuiGraphics g, int left, int top, int mx, int my) {
        this.left = left;
        this.top = top;
        refresh();
        var font = Minecraft.getInstance().font;
        if (sheet != null) {
            renderSheet(g, mx, my);
            return;
        }
        if (rows.isEmpty()) {
            ExcavationHolo.centered(g, font, text("index_loading"), left + LIST_X + LIST_W / 2, top + LIST_Y + LIST_H / 2 - 4,
                ExcavationHolo.LIT);
            return;
        }
        Form hovered = null;
        Row hoveredRow = null;
        for (int i = 0; i < VISIBLE && scroll + i < rows.size(); i++) {
            var row = rows.get(scroll + i);
            int y = lineY(i), cy = y + HEADER;
            Component range = Component.literal(row.evolves()
                ? String.format("#%03d – #%03d", row.number(), row.number() + 2)
                : String.format("#%03d", row.number()));
            ExcavationHolo.text(g, font, range, left + CARDS_X + 1, y, ExcavationHolo.DIM);
            for (var stage : Stage.values()) {
                if (stage != Stage.CHILD && !row.evolves()) break;
                var form = form(row, stage);
                int x = cardX(stage);
                boolean hover = mx >= x && mx < x + CARD_W && my >= cy && my < cy + CARD_H;
                if (hover) {
                    hovered = form;
                    hoveredRow = row;
                }
                card(g, form, x, cy, hover, mx, my);
                if (stage != Stage.EVOLVED) ExcavationHolo.centered(g, font, Component.literal(">"), x + CARD_W + ARROW / 2,
                    cy + 18, ExcavationHolo.DIM);
            }
        }
        scrollbar(g);
        if (hovered != null) tooltip(g, hoveredRow, hovered, mx, my);
    }

    // ---------------------------------------------------------------- species sheet

    private static final int BACK_X = 14, BACK_Y = 26, BACK_W = 60, MODEL_X = 16, MODEL_Y = 46, MODEL_W = 130, MODEL_H = 140,
        SHEET_SWATCH_Y = 194, INFO_X = 158, BAR_X = 204, BAR_W = 88;

    private int sheetSwatchX(int variant) {
        return left + MODEL_X + MODEL_W / 2 - 22 + variant * SWATCH_STEP;
    }

    private boolean sheetClicked(double mx, double my) {
        int bx = left + BACK_X, by = top + BACK_Y;
        if (mx >= bx && mx < bx + BACK_W && my >= by && my < by + 14) {
            closeSheet();
            UiSounds.play("prizmod.page", 1F);
            return true;
        }
        for (int v = 0; v < VARIANTS; v++) {
            int sx = sheetSwatchX(v), sy = top + SHEET_SWATCH_Y;
            if ((sheet.variants() & (1 << v)) != 0 && mx >= sx && mx < sx + SWATCH_W && my >= sy && my < sy + SWATCH_H) {
                chosenColor.put(sheet.key(), v);
                UiSounds.play("prizmod.page", .7F);
                return true;
            }
        }
        return true;
    }

    private void renderSheet(GuiGraphics g, int mx, int my) {
        var font = Minecraft.getInstance().font;
        var form = sheet;
        var info = index.get(form.key());
        int bx = left + BACK_X, by = top + BACK_Y;
        boolean backHover = mx >= bx && mx < bx + BACK_W && my >= by && my < by + 14;
        ExcavationHolo.plate(g, bx, by, BACK_W, 14, backHover ? 1 : 0);
        ExcavationHolo.centered(g, font, Component.literal("< ").append(text("back")), bx + BACK_W / 2, by + 3, ExcavationHolo.TEXT);
        var number = Component.literal(String.format("#%03d", info == null ? sheetRow.number() : info.number()));
        ExcavationHolo.text(g, font, number, bx + BACK_W + 10, by + 3, ExcavationHolo.DIM);
        ExcavationHolo.text(g, font, SpectrobeNames.name(form.key(), false), bx + BACK_W + 14 + font.width(number), by + 3,
            ExcavationHolo.TEXT);

        // The model, in the chosen color, with the color buttons under it.
        int x = left + MODEL_X, y = top + MODEL_Y;
        RenderSystem.enableBlend();
        g.fill(x + 1, y + 1, x + MODEL_W - 1, y + MODEL_H - 1, 0x730a3a40);
        g.renderOutline(x, y, MODEL_W, MODEL_H, 0xb465ffeb);
        int color = chosen(form);
        if (!preview.model(g, null, form.key(), form.stage().name(), color, x, y, MODEL_W, MODEL_H, mx, my))
            g.blit(SpectrobeIcons.icon(form.key(), color), x + MODEL_W / 2 - 32, y + MODEL_H / 2 - 32, 0, 0, 64, 64, 64, 64);
        for (int v = 0; v < VARIANTS; v++) {
            int sx = sheetSwatchX(v), sy = top + SHEET_SWATCH_Y;
            swatch(g, form, v, sx, sy, mx, my);
        }

        int ix = left + INFO_X;
        int row = top + 48;
        ExcavationHolo.text(g, font, text("sheet_element"), ix, row, ExcavationHolo.DIM);
        ExcavationHolo.text(g, font, Component.translatable("tooltip.spectrobesreforged.type." + form.element()), ix + 60, row,
            PrizmodUi.elementColor(form.element()));
        ExcavationHolo.text(g, font, text("sheet_range"), ix + 120, row, ExcavationHolo.DIM);
        ExcavationHolo.text(g, font, Component.literal(String.valueOf(SyncedGameData.range(form.key()))), ix + 170, row,
            ExcavationHolo.TEXT);

        ExcavationHolo.text(g, font, text("sheet_stats"), ix, top + 64, ExcavationHolo.LIT);
        var stats = info == null ? List.<Integer>of() : info.stats();
        String[] labels = { "sheet_hp", "sheet_attack", "sheet_defense" };
        for (int k = 0; k < 3; k++) {
            int sy = top + 76 + k * 18;
            ExcavationHolo.text(g, font, text(labels[k]), ix, sy, ExcavationHolo.TEXT);
            ExcavationHolo.well(g, left + BAR_X, sy, BAR_W, 7);
            if (stats.size() != 6) continue;
            int base = stats.get(k * 2), max = stats.get(k * 2 + 1), inner = BAR_W - 2;
            int maxWidth = Math.min(inner, inner * max / STAT_SCALE), baseWidth = Math.min(maxWidth, inner * base / STAT_SCALE);
            g.fill(left + BAR_X + 1, sy + 2, left + BAR_X + 1 + maxWidth, sy + 5, 0x6e2fb4d2);
            ExcavationHolo.fill(g, left + BAR_X + 1, sy + 2, baseWidth, 0xff2fb4d2);
            var values = Component.literal(base + " → " + max);
            ExcavationHolo.text(g, font, values, left + LIST_X + LIST_W - 5 - font.width(values), sy, ExcavationHolo.TEXT);
        }

        ExcavationHolo.text(g, font, text("sheet_evolution"), ix, top + 138, ExcavationHolo.LIT);
        String next = switch (form.stage()) {
            case CHILD -> sheetRow.adult();
            case ADULT -> sheetRow.evolved();
            case EVOLVED -> "";
        };
        if (next.isEmpty()) ExcavationHolo.text(g, font, text("sheet_no_evolution"), ix, top + 153, ExcavationHolo.DIM);
        else {
            var nextForm = form(sheetRow, form.stage() == Stage.CHILD ? Stage.ADULT : Stage.EVOLVED);
            if (nextForm.discovered()) {
                g.blit(SpectrobeIcons.icon(next, 0), ix, top + 149, 0, 0, 16, 16, 16, 16);
                ExcavationHolo.text(g, font, SpectrobeNames.name(next, false), ix + 20, top + 153, ExcavationHolo.TEXT);
            } else ExcavationHolo.text(g, font, Component.literal("???"), ix + 2, top + 153, ExcavationHolo.DIM);
            var rules = SyncedGameData.evolution(form.key());
            if (rules != null && rules.minerals() > 0)
                ExcavationHolo.text(g, font, text("sheet_minerals", rules.minerals()), ix + 90, top + 153, ExcavationHolo.DIM);
        }

        ExcavationHolo.text(g, font, text("sheet_biomes"), ix, top + 174, ExcavationHolo.LIT);
        var biomes = info == null ? List.<String>of() : info.biomes();
        Component biomeText = biomes.isEmpty() ? text("sheet_no_biome") : biomeNames(biomes);
        int line = top + 186;
        for (var part : font.split(biomeText, LIST_X + LIST_W - 6 - INFO_X)) {
            if (line > top + LIST_Y + LIST_H - 10) break;
            g.drawString(font, part, ix, line, biomes.isEmpty() ? ExcavationHolo.DIM : ExcavationHolo.TEXT, false);
            line += 10;
        }
    }

    /** "Savanna, Savanna Plateau" from biome ids, in the player's language. */
    private static Component biomeNames(List<String> biomes) {
        var text = Component.empty();
        for (int i = 0; i < biomes.size(); i++) {
            if (i > 0) text.append(", ");
            var id = ResourceLocation.tryParse(biomes.get(i));
            text.append(id == null ? Component.literal(biomes.get(i))
                : Component.translatableWithFallback("biome." + id.getNamespace() + "." + id.getPath(), id.getPath()));
        }
        return text;
    }

    private void card(GuiGraphics g, Form form, int x, int y, boolean hover, int mx, int my) {
        var font = Minecraft.getInstance().font;
        RenderSystem.enableBlend();
        g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0x730a3a40);
        g.fill(x + 1, y + 1, x + CARD_W - 1, y + 2, 0x5096f0eb);
        g.renderOutline(x, y, CARD_W, CARD_H, hover ? ExcavationHolo.HI : 0xb465ffeb);
        int cx = x + CARD_W / 2;
        if (form.discovered()) {
            g.blit(SpectrobeIcons.icon(form.key(), chosen(form)), cx - 16, y + 8, 0, 0, 32, 32, 32, 32);
            ExcavationHolo.fitted(g, font, SpectrobeNames.name(form.key(), false), cx, y + 46, CARD_W - 8, ExcavationHolo.TEXT);
            for (int v = 0; v < VARIANTS; v++) swatch(g, form, v, swatchX(form.stage(), v), y + 62, mx, my);
            return;
        }
        // Not owned yet, or not in the mod yet: a silhouette in its property's color.
        int color = PrizmodUi.elementColor(form.element());
        float r = (color >> 16 & 0xff) / 255F, gr = (color >> 8 & 0xff) / 255F, b = (color & 0xff) / 255F;
        g.setColor(r * 0.45F, gr * 0.45F, b * 0.45F, 1F);
        g.blit(UNKNOWN_FORM, cx - 16, y + 8, 0, 0, 32, 32, 32, 32);
        g.setColor(1F, 1F, 1F, 1F);
        if (form.playable()) {
            ExcavationHolo.centered(g, font, Component.literal("???"), cx, y + 46, ExcavationHolo.DIM);
            for (int v = 0; v < VARIANTS; v++) g.renderOutline(swatchX(form.stage(), v), y + 62, SWATCH_W, SWATCH_H, 0xff3a4d58);
        } else {
            ExcavationHolo.fitted(g, font, SpectrobeNames.name(form.key(), false), cx, y + 46, CARD_W - 8, ExcavationHolo.DIM);
            ExcavationHolo.fitted(g, font, text(form.stage() == Stage.ADULT ? "index_next_chapter" : "index_later"), cx, y + 62,
                CARD_W - 8, ExcavationHolo.DIM);
        }
    }

    /** One color button: the variant's main tone; the one on the portrait is rimmed. */
    private void swatch(GuiGraphics g, Form form, int variant, int x, int y, int mx, int my) {
        if ((form.variants() & (1 << variant)) == 0) {
            g.fill(x, y, x + SWATCH_W, y + SWATCH_H, 0x96062e36);
            g.renderOutline(x, y, SWATCH_W, SWATCH_H, 0xff3a4d58);
            return;
        }
        boolean hover = mx >= x && mx < x + SWATCH_W && my >= y && my < y + SWATCH_H;
        ExcavationHolo.plate(g, x, y, SWATCH_W, SWATCH_H, hover ? 1 : 0);
        g.fill(x + 2, y + 2, x + SWATCH_W - 2, y + SWATCH_H - 2, swatchColor(form.key(), variant, form.element()));
        if (variant == chosen(form)) g.renderOutline(x, y, SWATCH_W, SWATCH_H, ExcavationHolo.HI);
    }

    /** The most colorful average of a variant's icon, read once from its texture. */
    private static int swatchColor(String species, int variant, String element) {
        var location = SpectrobeIcons.icon(species, variant);
        return SWATCHES.computeIfAbsent(location, key -> {
            var resource = Minecraft.getInstance().getResourceManager().getResource(key);
            if (resource.isEmpty()) return PrizmodUi.elementColor(element);
            try (var in = resource.get().open(); var image = NativeImage.read(in)) {
                double red = 0, green = 0, blue = 0, weight = 0;
                for (int px = 0; px < image.getWidth(); px++) for (int py = 0; py < image.getHeight(); py++) {
                    int abgr = image.getPixelRGBA(px, py);
                    if ((abgr >>> 24) < 200) continue;
                    int r = abgr & 0xff, gr = abgr >> 8 & 0xff, b = abgr >> 16 & 0xff;
                    int max = Math.max(r, Math.max(gr, b)), min = Math.min(r, Math.min(gr, b));
                    double w = max == 0 ? 0 : (max - min) / 255.0;
                    red += r * w;
                    green += gr * w;
                    blue += b * w;
                    weight += w;
                }
                if (weight == 0) return PrizmodUi.elementColor(element);
                return 0xff000000 | (int) (red / weight) << 16 | (int) (green / weight) << 8 | (int) (blue / weight);
            } catch (Exception e) {
                return PrizmodUi.elementColor(element);
            }
        });
    }

    private void scrollbar(GuiGraphics g) {
        int max = maxScroll(rows.size(), VISIBLE);
        if (max == 0) return;
        int x = left + LIST_X + LIST_W - 8, y0 = top + LIST_Y + 3, track = LIST_H - 6;
        g.fill(x, y0, x + 4, y0 + track, 0xc8062e36);
        int thumb = Math.max(12, track * VISIBLE / rows.size());
        int ty = y0 + (track - thumb) * scroll / max;
        g.fill(x, ty, x + 4, ty + thumb, ExcavationHolo.alpha(ExcavationHolo.LIT, .9F));
    }

    private static void tooltip(GuiGraphics g, Row row, Form form, int mx, int my) {
        var font = Minecraft.getInstance().font;
        var lines = new ArrayList<Component>();
        lines.add(form.discovered() || !form.playable() ? SpectrobeNames.name(form.key(), false) : Component.literal("???"));
        lines.add(Component.translatable("tooltip.spectrobesreforged.type." + row.element()));
        if (!form.playable()) lines.add(text(form.stage() == Stage.ADULT ? "index_next_chapter" : "index_later"));
        else if (!form.discovered()) lines.add(text("index_undiscovered"));
        else {
            int seen = Integer.bitCount(form.variants());
            lines.add(text("index_colors", seen, VARIANTS));
            if (seen == VARIANTS) lines.add(text("index_all_colors"));
        }
        g.renderTooltip(font, lines, Optional.empty(), mx, my);
    }
}
