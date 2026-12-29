package com.jvprz.spectrobesreforged.client.hud;

import com.jvprz.spectrobesreforged.client.feature.team.ClientRaidAllies;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Fighters the other raid players have out, in a small box next to the Prizmod HUD: above it in the bottom corners,
 * below it in the top ones, on the same side. Portrait, owner, species and a thin health bar per fighter.
 */
final class RaidAlliesOverlay {

    private static final int WIDTH = 140, HEADER = 14, ROW = 16, PADDING = 3, MAX = 6;
    private static final int TEXT = 0xffe6eff5, MUTED = 0xff92a6b5;

    private RaidAlliesOverlay() {}

    static void draw(GuiGraphics g, Minecraft mc, SpectrobeHudOverlay.Box box) {
        if (!ClientConfig.hudTeam()) return;
        var allies = ClientRaidAllies.allies();
        int count = Math.min(MAX, allies.size());
        if (count == 0) return;
        SpectrobeHudOverlay.blend();
        int height = HEADER + count * ROW + PADDING;
        float scale = box.scale();
        float x = box.right() ? box.x() + box.width() * scale - WIDTH * scale : box.x();
        float y = box.bottom() ? box.y() - (height + SpectrobeHudOverlay.GAP + 1) * scale : box.y() + (box.height() + SpectrobeHudOverlay.GAP + 1) * scale;
        y = Mth.clamp(y, 2, mc.getWindow().getGuiScaledHeight() - height * scale - 2);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.fill(0, 0, WIDTH, height, 0xb0000000);
        g.renderOutline(0, 0, WIDTH, height, 0xff000000);
        g.drawString(mc.font, Component.translatable("gui.spectrobesreforged.hud.allies"), 4, 3, MUTED, true);
        for (int i = 0; i < count; i++) {
            var ally = allies.get(i);
            int ry = HEADER + i * ROW;
            if (SpectrobeIcons.exists(ally.species(), ally.color()))
                g.blit(SpectrobeIcons.icon(ally.species(), ally.color()), 4, ry, 0, 0, 14, 14, 14, 14);
            String owner = mc.font.plainSubstrByWidth(ally.player(), 54);
            int ownerWidth = mc.font.width(owner);
            g.drawString(mc.font, owner, 21, ry + 1, TEXT, true);
            int speciesWidth = WIDTH - 25 - ownerWidth - 4;
            if (speciesWidth > 8) g.drawString(
                mc.font,
                mc.font.plainSubstrByWidth(SpectrobeNames.name(ally.species(), false).getString(), speciesWidth),
                21 + ownerWidth + 4,
                ry + 1,
                MUTED,
                true
            );
            float health = ally.maxHealth() <= 0 ? 0 : Mth.clamp(ally.health() / ally.maxHealth(), 0, 1);
            g.fill(21, ry + 11, WIDTH - 4, ry + 13, 0xff122029);
            g.fill(21, ry + 11, 21 + Math.round((WIDTH - 25) * health), ry + 13, health > .25F ? 0xff75cbb3 : 0xffe78e85);
        }
        g.pose().popPose();
    }
}
