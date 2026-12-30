package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationHolo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The explorer's guide inside the Prizmod: the gameplay loop as short chapters, with each step ticked from the
 * player's own progress and a "next step" hint. Drawn inside the Prizmod panel, under its Guide tab.
 */
public final class PrizmodGuidePanel {

    private static final int LIST_WIDTH = 118, ROW = 20;

    private final Runnable close;
    private final List<Button> buttons = new ArrayList<>();
    private int selected = -1, x = Integer.MIN_VALUE, y;

    public PrizmodGuidePanel(Runnable close) {
        this.close = close;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.guide." + key, args);
    }

    /** Whether the player has this advancement, read from what the server has sent the client. */
    private static boolean advancement(String path) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return false;
        ClientAdvancements advancements = connection.getAdvancements();
        var holder = advancements.get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, path));
        if (holder == null) return false;
        var progress = advancements.progress.get(holder);
        return progress != null && progress.isDone();
    }

    static boolean done(GuideChapters.Step step) {
        return step.advancement() == null ? ClientPrizmodState.BABY != null : advancement(step.advancement());
    }

    /** The chapter list, the page well and the wiki plate, in panel coordinates. */
    private static final int LIST_X = 10, LIST_Y = 36, PAGE_X = 136, PAGE_Y = 36, PAGE_W = 220, PAGE_H = 184;

    private void rebuild(int left, int top) {
        x = left;
        y = top;
        if (selected < 0) selected = GuideChapters.firstOpen(PrizmodGuidePanel::done);
        var font = Minecraft.getInstance().font;
        buttons.clear();
        buttons.add(ExcavationHolo.button(font, text("wiki"), left + LIST_X, top + 204, LIST_WIDTH, 16, b -> openWiki()));
    }

    private void openWiki() {
        var mc = Minecraft.getInstance();
        var chapter = GuideChapters.CHAPTERS.get(selected);
        ConfirmLinkScreen.confirmLinkNow(mc.screen, GuideChapters.wikiUrl(chapter.wiki(), mc.getLanguageManager().getSelected()));
    }

    public void close() {
        close.run();
    }

    private int listX() {
        return x + LIST_X;
    }

    private int listY() {
        return y + LIST_Y;
    }

    public boolean mouseClicked(double mx, double my, int button) {
        for (var b : buttons) if (b.mouseClicked(mx, my, button)) return true;
        for (int i = 0; i < GuideChapters.CHAPTERS.size(); i++) {
            int ry = listY() + i * ROW;
            if (mx >= listX() && mx < listX() + LIST_WIDTH && my >= ry && my < ry + ROW - 2) {
                selected = i;
                return true;
            }
        }
        return true;
    }

    public boolean mouseScrolled(double vertical) {
        if (vertical != 0) selected = Math.clamp(selected + (vertical < 0 ? 1 : -1), 0, GuideChapters.CHAPTERS.size() - 1);
        return true;
    }

    /** "Steps a/b" for the Prizmod's title row. */
    public Component progress() {
        return text("progress", GuideChapters.requiredDone(PrizmodGuidePanel::done), GuideChapters.requiredSteps());
    }

    /** Draws the guide inside the Prizmod panel whose corner is {@code left}, {@code top}. */
    public void render(GuiGraphics g, int left, int top, int mx, int my, float partial) {
        if (x != left || y != top || buttons.isEmpty()) rebuild(left, top);
        var font = Minecraft.getInstance().font;
        int doneCount = GuideChapters.requiredDone(PrizmodGuidePanel::done), total = GuideChapters.requiredSteps();
        int barWidth = 344 * doneCount / Math.max(1, total);
        ExcavationHolo.fill(g, x + 11, y + 26, barWidth, 0xff2fb4d2);

        // Chapter list.
        for (int i = 0; i < GuideChapters.CHAPTERS.size(); i++) {
            var chapter = GuideChapters.CHAPTERS.get(i);
            int ry = listY() + i * ROW;
            boolean hover = mx >= listX() && mx < listX() + LIST_WIDTH && my >= ry && my < ry + ROW - 2;
            boolean complete = GuideChapters.chapterDone(chapter, PrizmodGuidePanel::done);
            ExcavationHolo.plate(g, listX(), ry, LIST_WIDTH, ROW - 2, i == selected || hover ? 1 : 0);
            String label = font.plainSubstrByWidth(text(chapter.key() + ".name").getString(), LIST_WIDTH - (complete ? 20 : 10));
            ExcavationHolo.text(g, font, Component.literal(label), listX() + 5, ry + 5,
                complete ? 0xff8fe3b0 : i == selected ? ExcavationHolo.HI : ExcavationHolo.TEXT);
            if (complete) ExcavationHolo.tick(g, listX() + LIST_WIDTH - 11, ry + 7);
        }

        // The selected chapter's page.
        var chapter = GuideChapters.CHAPTERS.get(selected);
        int px = x + PAGE_X, py = y + PAGE_Y, pw = PAGE_W, ph = PAGE_H;
        int cy = py + 6;
        ExcavationHolo.text(g, font, text(chapter.key() + ".name"), px + 6, cy, ExcavationHolo.HI);
        cy += 12;
        for (var line : font.split(text(chapter.key() + ".intro"), pw - 12)) {
            g.drawString(font, line, px + 6, cy, ExcavationHolo.LIT, false);
            cy += 10;
        }
        cy += 3;
        int ix = px + 6;
        for (int i = 0; i < chapter.icons().size(); i++) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(chapter.icons().get(i)));
            g.renderItem(new ItemStack(item), ix, cy);
            ix += 18;
            if (i + 1 < chapter.icons().size()) {
                g.drawString(font, "→", ix, cy + 4, 0xff5fdcff, false);
                ix += 10;
            }
        }
        cy += 21;
        for (var step : chapter.steps()) {
            boolean stepDone = done(step);
            if (stepDone) ExcavationHolo.tick(g, px + 6, cy + 1);
            else g.renderOutline(px + 6, cy, 7, 7, 0xff536e72);
            Component label = text("step." + step.key());
            if (step.optional()) label = Component.empty().append(label).append(" ").append(text("optional"));
            for (var line : font.split(label, pw - 22)) {
                g.drawString(font, line, px + 16, cy, stepDone ? ExcavationHolo.DIM : ExcavationHolo.TEXT, false);
                cy += 10;
            }
            cy += 2;
        }
        var next = GuideChapters.nextStep(chapter, PrizmodGuidePanel::done);
        Component hint = next == null ? text("chapter_done") : text("next", text("step." + next.key() + ".hint"));
        var hintLines = font.split(hint, pw - 16);
        int hy = py + ph - 6 - hintLines.size() * 10;
        if (hy > cy) {
            g.fill(px + 4, hy - 4, px + pw - 4, py + ph - 3, 0xaa223846);
            g.fill(px + 4, hy - 4, px + 6, py + ph - 3, next == null ? 0xff4fbf7d : ExcavationHolo.AMBER);
            for (var line : hintLines) {
                g.drawString(font, line, px + 10, hy, ExcavationHolo.TEXT, false);
                hy += 10;
            }
        }
        for (var b : buttons) b.render(g, mx, my, partial);
    }
}
