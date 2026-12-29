package com.jvprz.spectrobesreforged.client.screen.prizmod;

import static com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodUi.text;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.common.feature.battle.Battle;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeLevels;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Left panel of the Prizmod: name, stage and element, 3D preview, level and XP, quality, medals,
 * stats and evolution progress of the selected Spectrobe. All coordinates are screen-absolute.
 */
public final class PrizmodDetailsPanel {

    public static final int WIDTH = 156;
    /** Rows of the right-hand column, relative to the screen's top edge. */
    private static final int STRONG_Y = 96, WEAK_Y = 106;
    public static final int MEDAL_Y = 117;
    private static final ResourceLocation CROWN = medal("crown"), COOP = medal("coop");

    private final Font font;
    private final PrizmodPreview preview = new PrizmodPreview();

    public PrizmodDetailsPanel(Font font) {
        this.font = font;
    }

    private static ResourceLocation medal(String name) {
        return ResourceLocation.fromNamespaceAndPath("spectrobesreforged", "textures/gui/medals/" + name + ".png");
    }

    public void clear() {
        preview.clear();
    }

    /**
     * @param left x of the panel's inner content
     * @param serums the open list shows serums instead of minerals
     * @param empty the open list has nothing to offer
     * @param top y of the screen's top edge (the panel's rows are laid out from it)
     */
    public void render(GuiGraphics g, ClientPrizmodState.Entry e, int left, int top, int mouseX, int mouseY,
            boolean feeding, boolean serums, boolean empty) {
        int x = left, y = top;
        String title = font.plainSubstrByWidth(SpectrobeNames.name(e.species(), false).getString(), WIDTH - 27);
        g.drawString(font, title, x, y + 29, 0xffe1f0f5, false);
        if (feeding) {
            g.drawString(font, text(serums ? "choose_serum" : "choose_mineral"), x, y + 42, 0xffa3c8da, false);
            if (empty) g.drawWordWrap(font, text(serums ? "no_serums" : "no_minerals"), x, y + 73, 145, 0xffb5c8d4);
            return;
        }
        g.drawString(
            font,
            Component.empty()
                .append(Component.translatable("spectrobe.stage." + e.stage().toLowerCase(Locale.ROOT)))
                .append(" · ")
                .append(
                    e.element().equals("unknown")
                        ? Component.literal("?")
                        : Component.translatable("tooltip.spectrobesreforged.type." + e.element())
                ),
            x,
            y + 43,
            0xff9eb6c5,
            false
        );
        preview.render(g, e, x, y + 52, mouseX, mouseY);
        int dataX = x + 90;
        g.drawString(font, text("level", e.level()), dataX, y + 55, 0xff9cdbf7, false);
        int needed = SpectrobeLevels.required(e.level());
        var xp = needed == 0 ? text("max_level") : text("xp", e.xp(), needed);
        scaled(g, xp, dataX, y + 67, 55F, 0xffa8cfe4);
        g.fill(dataX, y + 77, dataX + 54, y + 80, 0xff0e1b24);
        g.fill(dataX, y + 77, dataX + (needed == 0 ? 54 : (int) Math.min(54, (54L * e.xp()) / needed)), y + 80, DeviceUi.ACCENT);
        if (e.quality() >= 0) g.drawString(
            font,
            font.plainSubstrByWidth(text("quality", SpectrobeLevels.qualityPercent(e.quality())).getString(), 55),
            dataX,
            y + 85,
            0xffdfcf8e,
            false
        );
        matchUp(g, Battle.strongAgainst(e.element()), true, dataX, y + STRONG_Y);
        matchUp(g, Battle.weakAgainst(e.element()), false, dataX, y + WEAK_Y);
        if (!e.progress().awakenedByName().isBlank())
            scaled(g, text("awakened_by", e.progress().awakenedByName()), x, y + 159, WIDTH - 10F, 0xffa4bdc8);
        if (e.crowned()) medalSlot(g, CROWN, dataX, y + MEDAL_Y);
        if (e.cooperative()) medalSlot(g, COOP, dataX + 16, y + MEDAL_Y);
        g.drawString(font, text("health", e.hpCur(), e.hp()), x, y + 124, 0xff9fd8b9, false);
        g.drawString(font, text("stats", e.atk(), e.def()), x, y + 135, 0xffd1dce4, false);
        var rules = SyncedGameData.evolution(e.species());
        Component progress =
            rules == null || rules.minerals() == 0
                ? text("counters", e.mineralsFed(), e.battles())
                : text("evolution_minerals", Math.min(e.mineralsFed(), rules.minerals()), rules.minerals());
        g.drawString(font, font.plainSubstrByWidth(progress.getString(), WIDTH - 10), x, y + 146, 0xff93a9b7, false);
        // An Adult's custom part and what it does.
        var part = com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.byId(e.progress().part());
        if (part != null) scaled(g, text(part.type() == com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.Type.ATTACK ? "part_attack" : "part_defense",
            Component.translatable(part.formKey())), x, y + 170, WIDTH - 10F, 0xfff4e3a1);
    }

    /**
     * One element match-up row: a green up arrow (strong against) or a red down arrow (weak against),
     * the element's icon and its name. Elements without match-ups (Dark, unknown) draw nothing.
     */
    private void matchUp(GuiGraphics g, String element, boolean strong, int x, int y) {
        if (element.isEmpty()) return;
        int color = strong ? 0xff8fdc9a : 0xffe58b7c;
        for (int row = 0; row < 3; row++) {
            int inset = strong ? 2 - row : row;
            g.fill(x + inset, y + 2 + row, x + 5 - inset, y + 3 + row, color);
        }
        g.blit(typeIcon(element), x + 7, y, 8, 8, 0, 0, 16, 16, 16, 16);
        scaled(g, Component.translatable("tooltip.spectrobesreforged.type." + element), x + 17, y, 38F,
            PrizmodUi.elementColor(element));
    }

    private static ResourceLocation typeIcon(String element) {
        return ResourceLocation.fromNamespaceAndPath("spectrobesreforged", "textures/gui/type/" + element + ".png");
    }

    /** "Strong against" / "Weak against" tooltip over the match-up rows; {@code left} is the panel's content x. */
    public boolean matchUpTooltip(GuiGraphics g, ClientPrizmodState.Entry entry, int left, int top, int mouseX, int mouseY) {
        String strong = Battle.strongAgainst(entry.element()), weak = Battle.weakAgainst(entry.element());
        int x = left + 90;
        if (strong.isEmpty() || mouseX < x || mouseX >= x + 56 || mouseY < top + STRONG_Y || mouseY >= top + WEAK_Y + 9)
            return false;
        g.renderTooltip(font, List.of(
            text("strong_against", Component.translatable("tooltip.spectrobesreforged.type." + strong)),
            text("weak_against", Component.translatable("tooltip.spectrobesreforged.type." + weak))
        ), Optional.empty(), mouseX, mouseY);
        return true;
    }

    /** Draws text shrunk to fit {@code maxWidth}. */
    private void scaled(GuiGraphics g, Component text, int x, int y, float maxWidth, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        float scale = Math.min(1F, maxWidth / Math.max(1, font.width(text)));
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static void medalSlot(GuiGraphics g, ResourceLocation texture, int x, int y) {
        g.fill(x, y, x + 13, y + 11, 0xff14232e);
        g.blit(texture, x + 2, y + 1, 0, 0, 9, 9, 9, 9);
    }

    /** Medal tooltips; {@code x} and {@code y} are the top-left of the first medal slot. */
    public boolean medalTooltip(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int mouseX, int mouseY) {
        if (entry.crowned() && mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 11) {
            g.renderTooltip(font, List.of(
                Component.translatable("tooltip.spectrobesreforged.excavation_crown"),
                Component.translatable("tooltip.spectrobesreforged.medal_perfect_obtained")
            ), Optional.empty(), mouseX, mouseY);
            return true;
        }
        x += 16;
        if (entry.cooperative() && mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 11) {
            g.renderTooltip(font, List.of(
                Component.translatable("tooltip.spectrobesreforged.excavation_cooperative"),
                Component.translatable("tooltip.spectrobesreforged.medal_cooperative_obtained")
            ), Optional.empty(), mouseX, mouseY);
            return true;
        }
        return false;
    }

    /** Every evolution requirement with its progress, for the progress line's tooltip. */
    public static void addEvolutionProgress(List<Component> lines, ClientPrizmodState.Entry entry) {
        var rules = SyncedGameData.evolution(entry.species());
        if (rules == null) return;
        if (rules.minerals() > 0) lines.add(
            text("evolution_minerals", Math.min(entry.mineralsFed(), rules.minerals()), rules.minerals())
        );
        if (rules.level() > 0) lines.add(text("evolution_level", Math.min(entry.level(), rules.level()), rules.level()));
        if (rules.battles() > 0) lines.add(
            text("evolution_battles", Math.min(entry.battles(), rules.battles()), rules.battles())
        );
        // Only lines whose Adult is not playable yet are "coming in a later chapter".
        if (SyncedGameData.playableAdult(entry.species()) == null) lines.add(text("evolution_pending"));
    }
}
