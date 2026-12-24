package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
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
 * player's own progress and a "next step" hint. Drawn as a modal inside the Prizmod screen, like the index.
 */
public final class PrizmodGuidePanel {

    private static final int LIST_WIDTH = 118, ROW = 20;
    private static java.lang.reflect.Field progressField;

    private final Runnable close;
    private final List<Button> buttons = new ArrayList<>();
    private int selected = -1, x, y, w, h, builtWidth = -1, builtHeight = -1;

    public PrizmodGuidePanel(Runnable close) {
        this.close = close;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.guide." + key, args);
    }

    /** Whether the player has this advancement, read from what the server has sent the client. */
    @SuppressWarnings("unchecked")
    private static boolean advancement(String path) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return false;
        ClientAdvancements advancements = connection.getAdvancements();
        var holder = advancements.get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, path));
        if (holder == null) return false;
        try {
            if (progressField == null) {
                for (var field : ClientAdvancements.class.getDeclaredFields())
                    if (Map.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        progressField = field;
                        break;
                    }
            }
            var progress = ((Map<AdvancementHolder, AdvancementProgress>) progressField.get(advancements)).get(holder);
            return progress != null && progress.isDone();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    static boolean done(GuideChapters.Step step) {
        return step.advancement() == null ? ClientPrizmodState.BABY != null : advancement(step.advancement());
    }

    private void rebuild(int width, int height) {
        builtWidth = width;
        builtHeight = height;
        w = Math.min(340, width - 16);
        h = Math.min(236, height - 16);
        x = (width - w) / 2;
        y = (height - h) / 2;
        if (selected < 0) selected = GuideChapters.firstOpen(PrizmodGuidePanel::done);
        var font = Minecraft.getInstance().font;
        buttons.clear();
        buttons.add(DeviceUi.button(font, text("back"), x + 8, y + h - 24, 80, 16, b -> close.run()));
        buttons.add(DeviceUi.button(font, text("wiki"), x + w - 118, y + h - 24, 110, 16, b -> openWiki()));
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
        return x + 8;
    }

    private int listY() {
        return y + 40;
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

    public void render(GuiGraphics g, int width, int height, int mx, int my, float partial) {
        if (builtWidth != width || builtHeight != height) rebuild(width, height);
        var font = Minecraft.getInstance().font;
        g.fill(0, 0, width, height, 0xb0081017);
        DeviceUi.frame(g, x, y, w, h);
        g.fill(x + 5, y + 5, x + w - 5, y + 22, 0xff30434a);
        g.drawString(font, text("title"), x + 10, y + 10, 0xffd0eee4, false);
        int doneCount = GuideChapters.requiredDone(PrizmodGuidePanel::done), total = GuideChapters.requiredSteps();
        var steps = text("progress", doneCount, total);
        g.drawString(font, steps, x + w - 10 - font.width(steps), y + 10, 0xffa6c1cd, false);
        g.fill(x + 8, y + 27, x + w - 8, y + 31, 0xff0e1b24);
        g.fill(x + 8, y + 27, x + 8 + (w - 16) * doneCount / Math.max(1, total), y + 31, 0xff5fdcff);

        // Chapter list.
        for (int i = 0; i < GuideChapters.CHAPTERS.size(); i++) {
            var chapter = GuideChapters.CHAPTERS.get(i);
            int ry = listY() + i * ROW;
            boolean hover = mx >= listX() && mx < listX() + LIST_WIDTH && my >= ry && my < ry + ROW - 2;
            boolean complete = GuideChapters.chapterDone(chapter, PrizmodGuidePanel::done);
            g.fill(listX(), ry, listX() + LIST_WIDTH, ry + ROW - 2, i == selected ? 0xff2a4350 : hover ? 0xff223846 : 0xff1c2a34);
            g.renderOutline(listX(), ry, LIST_WIDTH, ROW - 2, i == selected ? DeviceUi.ACCENT : 0xff2f4049);
            String label = (complete ? "✓ " : "") + text(chapter.key() + ".name").getString();
            g.drawString(font, font.plainSubstrByWidth(label, LIST_WIDTH - 8), listX() + 5, ry + 5, complete ? 0xff8fe3b0 : i == selected ? 0xffe1f0f5 : 0xffa6c1cd, false);
        }

        // The selected chapter's page.
        var chapter = GuideChapters.CHAPTERS.get(selected);
        int px = listX() + LIST_WIDTH + 8, py = listY(), pw = x + w - 8 - px, ph = y + h - 30 - py;
        g.fill(px, py, px + pw, py + ph, 0xff1c2a34);
        g.renderOutline(px, py, pw, ph, 0xff2f4049);
        int cy = py + 6;
        g.drawString(font, text(chapter.key() + ".name"), px + 6, cy, 0xffe1f0f5, false);
        cy += 12;
        for (var line : font.split(text(chapter.key() + ".intro"), pw - 12)) {
            g.drawString(font, line, px + 6, cy, 0xffa6c1cd, false);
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
            g.drawString(font, stepDone ? "✓" : "○", px + 6, cy, stepDone ? 0xff4fbf7d : 0xff536e72, false);
            Component label = text("step." + step.key());
            if (step.optional()) label = Component.empty().append(label).append(" ").append(text("optional"));
            for (var line : font.split(label, pw - 22)) {
                g.drawString(font, line, px + 16, cy, stepDone ? 0xff8fa6b2 : 0xffd0eee4, false);
                cy += 10;
            }
            cy += 2;
        }
        var next = GuideChapters.nextStep(chapter, PrizmodGuidePanel::done);
        Component hint = next == null ? text("chapter_done") : text("next", text("step." + next.key() + ".hint"));
        var hintLines = font.split(hint, pw - 16);
        int hy = py + ph - 6 - hintLines.size() * 10;
        if (hy > cy) {
            g.fill(px + 4, hy - 4, px + pw - 4, py + ph - 3, 0xff223846);
            g.fill(px + 4, hy - 4, px + 6, py + ph - 3, next == null ? 0xff4fbf7d : 0xffffd270);
            for (var line : hintLines) {
                g.drawString(font, line, px + 10, hy, 0xffe1f0f5, false);
                hy += 10;
            }
        }
        for (var b : buttons) b.render(g, mx, my, partial);
    }
}
