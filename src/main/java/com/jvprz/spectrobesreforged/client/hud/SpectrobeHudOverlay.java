package com.jvprz.spectrobesreforged.client.hud;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.input.ModKeybinds;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Exploration companion and six future combat slots, using the server's existing snapshot. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class SpectrobeHudOverlay {

    private static final int WIDTH = 166;
    private static final int TEXT = 0xffe6eff5,
        MUTED = 0xff92a6b5,
        EDGE = 0xb34b6475;

    private SpectrobeHudOverlay() {}

    private static SpectrobeEntity cachedCompanion;
    private static long cachedAt = Long.MIN_VALUE;
    private static Object cachedLevel;
    /** Client ticks, which keep counting while the server's tick is frozen. */
    private static long clientTicks;
    /** Fitted HUD strings, rebuilt at most once per client tick instead of every frame. */
    private static final java.util.Map<String, String> FITTED = new java.util.HashMap<>();
    private static final String[] TEAM_KEYS = { "team0", "team1", "team2", "team3", "team4", "team5" };
    private static final String[] ALLY_KEYS = { "ally0", "ally1", "ally2", "ally3", "ally4", "ally5" };
    private static final String[] ALLY_SPECIES_KEYS = { "allys0", "allys1", "allys2", "allys3", "allys4", "allys5" };
    /** Raid allies: header, then one row (portrait, names, health bar) per fighter. */
    private static final int ALLY_HEADER = 15, ALLY_ROW = 16, ALLY_PADDING = 3;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        clientTicks++;
        FITTED.clear();
    }

    private static String fitted(Minecraft mc, String key, int width, java.util.function.Supplier<Component> text) {
        var cached = FITTED.get(key);
        if (cached == null) {
            cached = mc.font.plainSubstrByWidth(text.get().getString(), width);
            FITTED.put(key, cached);
        }
        return cached;
    }

    /** The player's companion within 32 blocks, searched at most once per client tick instead of every frame. */
    private static SpectrobeEntity companion(Minecraft mc) {
        long now = clientTicks;
        if (now != cachedAt || cachedLevel != mc.level || (cachedCompanion != null && cachedCompanion.isRemoved())) {
            var carriers = mc.level.getEntitiesOfClass(
                SpectrobeEntity.class,
                mc.player.getBoundingBox().inflate(32),
                companion -> companion.getOwner().orElse(null) == mc.player
            );
            cachedCompanion = carriers.isEmpty() ? null : carriers.getFirst();
            cachedAt = now;
            cachedLevel = mc.level;
        }
        return cachedCompanion;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (
            !ClientConfig.hudEnabled() ||
            mc.player == null ||
            mc.level == null ||
            mc.options.hideGui ||
            mc.player.isSpectator() ||
            mc.screen != null ||
            mc.getDebugOverlay().showDebugScreen()
        ) return;
        var child = ClientPrizmodState.BABY;
        if (child != null && !"CHILD".equalsIgnoreCase(child.stage())) child = null;
        int occupied = 0;
        for (int i = 0; i < 6; i++) if (team(i) != null) occupied++;
        if (child == null && occupied == 0) return;

        var g = event.getGuiGraphics();
        // A dedicated corner avoids vanilla health, hunger, hotbar, chat and the raid bar.
        float scale = ClientConfig.hudScale();
        boolean showTeam = ClientConfig.hudTeam() && occupied > 0;
        int baseHeight = showTeam ? ClientConfig.hudHeight() : 62;
        var allies = ClientConfig.hudTeam()
            ? com.jvprz.spectrobesreforged.client.feature.team.ClientRaidAllies.allies()
            : java.util.List.<com.jvprz.spectrobesreforged.common.network.S2CRaidAllies.Ally>of();
        int allyCount = Math.min(ALLY_KEYS.length, allies.size());
        int panelHeight = baseHeight + (allyCount == 0 ? 0 : ALLY_HEADER + allyCount * ALLY_ROW + ALLY_PADDING);
        float px =
            8 + (Math.max(0, mc.getWindow().getGuiScaledWidth() - 16 - WIDTH * scale) * ClientConfig.hudX()) / 100f;
        float py =
            8 +
            (Math.max(0, mc.getWindow().getGuiScaledHeight() - 16 - panelHeight * scale) * ClientConfig.hudY()) / 100f;
        g.pose().pushPose();
        g.pose().translate(px, py, 0);
        g.pose().scale(scale, scale, 1);
        int x = 0,
            y = 0;
        g.fill(x + 2, y + 2, x + WIDTH + 2, y + panelHeight + 2, 0x50000000);
        g.fill(x, y, x + WIDTH, y + panelHeight, 0xd0111b24);
        g.renderOutline(x, y, WIDTH, panelHeight, EDGE);
        g.fill(x + 1, y + 1, x + WIDTH - 1, y + 17, 0xc01d2e3b);
        g.drawString(mc.font, "PRIZMOD", x + 9, y + 5, 0xffb8d9e9, false);
        String key = fitted(mc, "key", 40, ModKeybinds.OPEN_PRIZMOD::getTranslatedKeyMessage);
        int keyWidth = Math.max(12, mc.font.width(key) + 6);
        g.fill(x + WIDTH - keyWidth - 6, y + 3, x + WIDTH - 6, y + 14, 0x70476576);
        g.drawString(mc.font, key, x + WIDTH - keyWidth - 3, y + 5, TEXT, false);

        int accent = child == null ? MUTED : elementColor(child.element());
        g.fill(x + 8, y + 22, x + 42, y + 56, 0xa0081119);
        g.fill(x + 8, y + 54, x + 42, y + 56, accent);
        if (child != null) {
            portrait(g, child, x + 10, y + 24, 30);
            var species = child.species();
            String name = fitted(mc, "child", 107, () -> SpectrobeNames.name(species, false));
            g.drawString(mc.font, name, x + 49, y + 24, TEXT, false);
            int badgeX = x + 65;
            if (child.crowned()) {
                g.drawString(
                    mc.font,
                    com.jvprz.spectrobesreforged.common.feature.training.MedalSprites.perfect(),
                    badgeX,
                    y + 5,
                    0xffffffff,
                    false
                );
                badgeX += 10;
            }
            if (child.cooperative()) g.drawString(
                mc.font,
                com.jvprz.spectrobesreforged.common.feature.training.MedalSprites.cooperative(),
                badgeX,
                y + 5,
                0xffffffff,
                false
            );
            var companion=companion(mc);
            boolean carrying=companion!=null &&companion.hasCarriedMineral();
            boolean scanning=companion!=null &&companion.isRangePaused();
            boolean busy=companion==null ||companion.hasCarriedMineral() ||companion.getReaction()==2;
            if (carrying) {
                var mineral = companion.getMainHandItem();
                g.renderItem(mineral, x + 49, y + 37);
                g.drawString(
                    mc.font,
                    fitted(mc, "mineral", 66, mineral::getHoverName),
                    x + 69,
                    y + 41,
                    MUTED,
                    false
                );
            }
            else {
                int remaining=com.jvprz.spectrobesreforged.client.feature.scanner.ClientScanCooldown.remaining();
                int ability=com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.cooldown();
                boolean combat=com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.ready();
                String label=fitted(mc,"label",87,()->combat?abilityLabel(ability):
                        scanning?Component.translatable("gui.spectrobesreforged.hud.scanning"):
                        busy?Component.translatable("gui.spectrobesreforged.hud.scan_busy"):
                        remaining>0?Component.translatable("gui.spectrobesreforged.hud.scan_recharge",(remaining+19)/20):
                        Component.translatable("gui.spectrobesreforged.hud.scan_ready",ModKeybinds.RANGE_SCAN.getTranslatedKeyMessage()));
                g.drawString(mc.font,label,x+49,y+41,
                        combat?(ability>0?MUTED:0xfff4e3a1):scanning?0xffe7bd75:busy?MUTED:remaining>0?MUTED:0xff83d7d4,false);
            }
            float partial=mc.getTimer().getGameTimeDeltaPartialTick(false);
            // In combat the icon shows the ability recharging instead of the scanner.
            if (com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.ready())
                drawAbilityIcon(g, x + 143, y + 38, com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.abilityReady());
            else drawScanIcon(g,x+143,y+38,
                    com.jvprz.spectrobesreforged.client.feature.scanner.ClientScanCooldown.ready(partial),scanning,busy);
        } else {
            g.drawString(mc.font, "—", x + 21, y + 34, MUTED, false);
            g.drawString(
                mc.font,
                fitted(mc, "no_child", Integer.MAX_VALUE, () -> Component.translatable("gui.spectrobesreforged.hud.no_child")),
                x + 49,
                y + 30,
                MUTED,
                false
            );
            // During raids the companion is stored, but the scan key still commands the team member that is out.
            int ability = com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.cooldown();
            if (com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.ready()) {
                String label = fitted(mc, "label", 87, () -> abilityLabel(ability));
                g.drawString(mc.font, label, x + 49, y + 41,
                    ability > 0 ? MUTED : 0xfff4e3a1, false);
                drawAbilityIcon(g, x + 143, y + 38, com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.abilityReady());
            }
        }

        if (showTeam) {
            int members = occupied;
            g.drawString(
                mc.font,
                fitted(mc, "team", Integer.MAX_VALUE, () -> Component.translatable("gui.spectrobesreforged.hud.team", members)),
                x + 9,
                y + 59,
                MUTED,
                false
            );
            for (int i = 0; i < 6; i++) {
                int sx = x + 9 + (ClientConfig.hudVertical() ? 0 : i * 25),
                    sy = y + 70 + (ClientConfig.hudVertical() ? i * 24 : 0);
                int slotWidth = ClientConfig.hudVertical() ? 148 : 22;
                var member = team(i);
                g.fill(sx, sy, sx + slotWidth, sy + 19, member == null ? 0x70303d48 : 0xd0203442);
                g.renderOutline(sx, sy, slotWidth, 19, member == null ? 0x60465b69 : elementColor(member.element()));
                // The slot the team keys point at, the one the send-out key acts on.
                if (member != null && i == com.jvprz.spectrobesreforged.client.feature.team.ClientTeamSelection.selected())
                    g.renderOutline(sx - 1, sy - 1, slotWidth + 2, 21, 0xfff4e3a1);
                if (member == null) {
                    g.drawString(mc.font, Integer.toString(i + 1), sx + 8, sy + 5, 0xff697e8d, false);
                } else {
                    portrait(g, member, sx + 3, sy + 1, 16);
                    com.jvprz.spectrobesreforged.client.feature.team.PartBadge.render(g, member.progress().part(), sx + 13, sy + 9);
                    // The member that is out wears a small light above its portrait.
                    if (com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.isOut(member.id())) {
                        g.fill(sx + slotWidth - 6, sy + 2, sx + slotWidth - 2, sy + 6, 0xff7fe0a0);
                        g.renderOutline(sx + slotWidth - 7, sy + 1, 6, 6, 0xff1d4a33);
                    }
                    if (ClientConfig.hudVertical()) g.drawString(
                        mc.font,
                        fitted(mc, TEAM_KEYS[i], 116, () -> SpectrobeNames.name(member.species(), false)),
                        sx + 25,
                        sy + 5,
                        TEXT,
                        false
                    );
                    float health = member.hp() <= 0 ? 0 : Mth.clamp(member.hpCur() / (float) member.hp(), 0, 1);
                    g.fill(sx + 2, sy + 16, sx + slotWidth - 2, sy + 18, 0xff122029);
                    g.fill(
                        sx + 2,
                        sy + 16,
                        sx + 2 + Math.round((slotWidth - 4) * health),
                        sy + 18,
                        health > .25F ? 0xff75cbb3 : 0xffe78e85
                    );
                }
            }
        }
        if (allyCount > 0) drawAllies(g, mc, allies, allyCount, x, y + baseHeight);
        g.pose().popPose();
    }

    /** Fighters the other raid players have out: small portrait, owner and species, thin health bar. */
    private static void drawAllies(
        GuiGraphics g,
        Minecraft mc,
        java.util.List<com.jvprz.spectrobesreforged.common.network.S2CRaidAllies.Ally> allies,
        int count,
        int x,
        int top
    ) {
        g.fill(x + 8, top + 1, x + WIDTH - 8, top + 2, 0x60465b69);
        g.drawString(
            mc.font,
            fitted(mc, "allies", WIDTH - 18, () -> Component.translatable("gui.spectrobesreforged.hud.allies")),
            x + 9,
            top + 5,
            MUTED,
            false
        );
        for (int i = 0; i < count; i++) {
            var ally = allies.get(i);
            int ry = top + ALLY_HEADER + i * ALLY_ROW;
            if (SpectrobeIcons.exists(ally.species(), ally.color()))
                g.blit(SpectrobeIcons.icon(ally.species(), ally.color()), x + 9, ry, 0, 0, 14, 14, 14, 14);
            else g.drawString(mc.font, "?", x + 13, ry + 3, MUTED, false);
            String owner = fitted(mc, ALLY_KEYS[i], 64, () -> Component.literal(ally.player()));
            int ownerWidth = mc.font.width(owner);
            g.drawString(mc.font, owner, x + 27, ry + 1, TEXT, false);
            int speciesWidth = WIDTH - 36 - ownerWidth - 6;
            if (speciesWidth > 8) g.drawString(
                mc.font,
                fitted(mc, ALLY_SPECIES_KEYS[i], speciesWidth, () -> SpectrobeNames.name(ally.species(), false)),
                x + 27 + ownerWidth + 6,
                ry + 1,
                MUTED,
                false
            );
            float health = ally.maxHealth() <= 0 ? 0 : Mth.clamp(ally.health() / ally.maxHealth(), 0, 1);
            int barLeft = x + 27, barRight = x + WIDTH - 9;
            g.fill(barLeft, ry + 11, barRight, ry + 13, 0xff122029);
            g.fill(
                barLeft,
                ry + 11,
                barLeft + Math.round((barRight - barLeft) * health),
                ry + 13,
                health > .25F ? 0xff75cbb3 : 0xffe78e85
            );
        }
    }

    private static Component abilityLabel(int ability) {
        return ability > 0
            ? Component.translatable("gui.spectrobesreforged.hud.ability_recharge", com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.abilityName(), Math.round(com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.abilityReady() * 100))
            : Component.translatable("gui.spectrobesreforged.hud.ability_ready", com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.abilityName(), ModKeybinds.RANGE_SCAN.getTranslatedKeyMessage());
    }

    /** The ability's recharge: a diamond that fills from the bottom and glows when ready. */
    public static void drawAbilityIcon(GuiGraphics g, int x, int y, float ready) {
        g.fill(x, y, x + 14, y + 16, 0xff152732);
        g.renderOutline(x, y, 14, 16, ready >= 1 ? 0xfff4e3a1 : 0xff405966);
        int filled = Math.round(12 * ready);
        for (int row = 0; row < 12; row++) {
            int half = row < 6 ? row + 1 : 12 - row;
            int color = (11 - row) < filled ? (ready >= 1 ? 0xfff4e3a1 : 0xffe78e85) : 0xff2a3d48;
            g.fill(x + 7 - half / 2 - 1, y + 2 + row, x + 7 + (half + 1) / 2, y + 3 + row, color);
        }
    }

    private static final int[][] SCAN_PIXELS={{4,2},{5,2},{6,2},{7,2},{3,3},{8,3},{2,4},{9,4},
            {2,5},{9,5},{2,6},{9,6},{2,7},{9,7},{3,8},{8,8},{4,9},{5,9},{6,9},{7,9}};
    public static void drawScanIcon(GuiGraphics g,int x,int y,float ready,boolean scanning,boolean busy) {
        int color=scanning?0xffe7bd75:busy?0xff687d8c:ready>=1?0xff83d7d4:0xff9bb7c9;
        g.fill(x,y,x+14,y+16,0xff152732);
        g.renderOutline(x,y,14,16,0xff405966);
        for(var pixel:SCAN_PIXELS)g.fill(x+1+pixel[0],y+1+pixel[1],x+2+pixel[0],y+2+pixel[1],color);
        g.fill(x+6,y+5,x+8,y+8,color);
        if(!scanning &&!busy &&ready<1) {
            int cover=(int)Math.ceil(12*(1-ready));
            g.fill(x+1,y+1,x+13,y+1+cover,0xb00a1119);
        }
        g.fill(x+2,y+13,x+12,y+15,0xff0b1720);
        if(!busy)g.fill(x+2,y+13,x+2+Math.round(10*ready),y+15,color);
    }

    public static boolean showsTeam() {
        if (!ClientConfig.hudTeam()) return false;
        for (int i = 0; i < 6; i++) if (team(i) != null) return true;
        return false;
    }

    private static ClientPrizmodState.Entry team(int index) {
        if (index >= ClientPrizmodState.TEAM.size()) return null;
        var entry = ClientPrizmodState.TEAM.get(index);
        return entry != null && ("ADULT".equalsIgnoreCase(entry.stage()) || "EVOLVED".equalsIgnoreCase(entry.stage()))
            ? entry
            : null;
    }

    private static int elementColor(String element) {
        return switch (element) {
            case "corona" -> 0xffe7a16e;
            case "aurora" -> 0xff83c9a5;
            case "flash" -> 0xff80bde8;
            default -> 0xff9bb3c6;
        };
    }

    private static void portrait(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int size) {
        var mc = Minecraft.getInstance();
        if (SpectrobeIcons.exists(entry.species(), entry.color()))
            g.blit(SpectrobeIcons.icon(entry.species(), entry.color()), x, y, 0, 0, size, size, size, size);
        else g.drawString(mc.font, "?", x + size / 2 - 2, y + size / 2 - 4, MUTED, false);
    }
}
