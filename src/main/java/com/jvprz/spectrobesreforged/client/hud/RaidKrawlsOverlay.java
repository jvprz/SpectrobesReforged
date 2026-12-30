package com.jvprz.spectrobesreforged.client.hud;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.team.ClientRaidKrawls;
import com.jvprz.spectrobesreforged.client.screen.HudLayoutScreen;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.network.S2CRaidKrawls;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Vortex raid HUD, at the top centre in place of the vanilla boss bar: a title and a single row with the Krawl
 * still standing. Up to six get a purple panel with icon, name (gold for each wave's leader), element gem, HP
 * gauge and exact HP; with more the row turns into compact slots (icon, gem and HP gauge, a gold portrait frame
 * for leaders), eight of them and a "+N" slot when more than nine stand. Defeated Krawl fold away; HP drops
 * smoothly with a pale trail of the damage.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class RaidKrawlsOverlay {

    private RaidKrawlsOverlay() {}

    private static final int WIDTH = 95, SLOT = 31, HEIGHT = 30, GAP = 1, TITLE = 11, TOP = 3, CAP = 9;
    /** Panels while this many stand at most; slots beyond, eight and "+N" past the row's nine. */
    private static final int BIG_MAX = 6, ROW_MAX = S2CRaidKrawls.MAX;
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/hud/panel_krawl.png"),
        MORE = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/hud/slot_krawl_more.png");
    private static final int GOLD = 0xffffd23c, TITLE_COLOR = 0xffdcbeff;

    /** One panel on screen; it outlives its Krawl briefly so it can fold away. */
    private static final class Shown {
        S2CRaidKrawls.Krawl krawl;
        float width, hp = -1, trail = -1, lastHp = -1;
        long trailHold;
        boolean gone, compact;
    }

    private static final Map<UUID, Shown> SHOWN = new LinkedHashMap<>();
    private static int players, standing;
    private static long lastFrame;

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (
            !ClientConfig.hudEnabled() ||
            mc.player == null ||
            mc.options.hideGui ||
            mc.screen instanceof HudLayoutScreen ||
            mc.getDebugOverlay().showDebugScreen()
        ) return;
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        track(ClientRaidKrawls.state(), dt);
        if (SHOWN.isEmpty()) return;
        draw(event.getGuiGraphics(), mc, dt);
    }

    private static float ease(float current, float target, float dt, float tau) {
        if (ClientConfig.reducedMotion() || current < 0) return target;
        float next = current + (target - current) * (1 - (float) Math.exp(-dt / tau));
        return Math.abs(target - next) < .002f * Math.max(1, Math.abs(target)) ? target : next;
    }

    private static void track(S2CRaidKrawls state, float dt) {
        if (!state.krawls().isEmpty()) {
            players = state.players();
            standing = state.standing();
        } else standing = Math.min(standing, ROW_MAX); // the raid ended: keep the layout while it folds, drop "+N"
        boolean compact = standing > BIG_MAX;
        int limit = standing > ROW_MAX ? ROW_MAX - 1 : ROW_MAX;
        for (var shown : SHOWN.values()) shown.gone = true;
        var ordered = new LinkedHashMap<UUID, Shown>();
        for (var krawl : state.krawls()) {
            var shown = SHOWN.get(krawl.id());
            if (shown == null) {
                shown = new Shown();
                // A raid that starts appears at once; Krawl joining later (a new player's wave) unfold.
                shown.width = SHOWN.isEmpty() ? (compact ? SLOT : WIDTH) : 0;
            }
            shown.krawl = krawl;
            shown.gone = false;
            ordered.put(krawl.id(), shown);
        }
        // Defeated ones stay in their place while they fold.
        var merged = new LinkedHashMap<UUID, Shown>();
        for (var entry : SHOWN.entrySet()) if (entry.getValue().gone) merged.put(entry.getKey(), entry.getValue());
        merged.putAll(ordered);
        var keep = new LinkedHashMap<UUID, Shown>();
        for (var id : order(merged)) keep.put(id, merged.get(id));
        SHOWN.clear();
        int living = 0;
        for (var entry : keep.entrySet()) {
            var shown = entry.getValue();
            // Past the row's room a Krawl waits folded (counted in "+N") until one in front falls.
            boolean room = !shown.gone && living++ < limit;
            float target = !room ? 0 : compact ? SLOT : WIDTH;
            shown.width = ClientConfig.reducedMotion() ? target : shown.width + (target - shown.width) * (1 - (float) Math.exp(-dt / .06f));
            if (Math.abs(target - shown.width) < .5f) shown.width = target;
            if (shown.gone && shown.width <= 0) continue;
            shown.compact = compact;
            SHOWN.put(entry.getKey(), shown);
        }
    }

    /** The server's order for the living, with each folding panel kept just before the one that followed it. */
    private static java.util.List<UUID> order(Map<UUID, Shown> merged) {
        var previous = new ArrayList<>(SHOWN.keySet());
        var result = new ArrayList<UUID>();
        for (var id : merged.keySet()) if (!merged.get(id).gone) result.add(id);
        for (var id : previous) {
            if (!merged.containsKey(id) || !merged.get(id).gone) continue;
            int at = previous.indexOf(id), insert = result.size();
            for (int i = at + 1; i < previous.size(); i++) {
                int found = result.indexOf(previous.get(i));
                if (found >= 0) {
                    insert = found;
                    break;
                }
            }
            result.add(insert, id);
        }
        return result;
    }

    private static void draw(GuiGraphics g, Minecraft mc, float dt) {
        var row = new ArrayList<>(SHOWN.values());
        int more = standing > ROW_MAX ? standing - (ROW_MAX - 1) : 0;
        int width = rowWidth(row) + (more > 0 ? GAP + SLOT : 0);
        if (width <= 0) return;
        double gui = mc.getWindow().getGuiScale();
        float scale = (float) (Math.max(1, Math.round(gui * ClientConfig.hudScale())) / gui);
        int screenW = mc.getWindow().getGuiScaledWidth();
        Component title = players > 1
            ? Component.translatable("message.spectrobesreforged.vortex.raid_bar", players)
            : Component.translatable("message.spectrobesreforged.vortex.raid_title");
        int box = Math.max(width, mc.font.width(title));
        float x0 = Math.round((screenW - box * scale) / 2 * (float) gui) / (float) gui;
        float y0 = Math.round(TOP * gui) / (float) gui;
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.drawString(mc.font, title, (box - mc.font.width(title)) / 2, 1, TITLE_COLOR, true);
        int x = (box - width) / 2, y = TITLE;
        for (var shown : row) {
            int w = Math.round(shown.width);
            if (w <= 0) continue;
            int full = shown.compact ? SLOT : WIDTH;
            if (w < full) SpectrobeHudOverlay.scissor(g, x, y, x + w, y + HEIGHT);
            if (shown.compact) drawSlot(g, mc, shown, x, y, dt);
            else drawPanel(g, mc, shown, x, y, dt);
            if (w < full) SpectrobeHudOverlay.unscissor(g);
            x += w + GAP;
        }
        if (more > 0) {
            g.blit(MORE, x, y, 0, 0, SLOT, HEIGHT, SLOT, HEIGHT);
            String label = "+" + more;
            g.drawString(mc.font, label, x + 4 + (19 - mc.font.width(label) + 1) / 2, y + 9, TITLE_COLOR, true);
        }
        RenderSystem.disableBlend();
        g.pose().popPose();
    }

    /** Compact slot: icon, gem and the HP gauge under the portrait; leaders get a gold portrait frame. */
    private static void drawSlot(GuiGraphics g, Minecraft mc, Shown shown, int x, int y, float dt) {
        var k = shown.krawl;
        g.blit(slotTexture(k.element()), x, y, 0, 0, SLOT, HEIGHT, SLOT, HEIGHT);
        icon(g, mc, k, x, y);
        if (k.leader()) {
            g.fill(x + 3, y + 3, x + 23, y + 4, GOLD);
            g.fill(x + 3, y + 22, x + 23, y + 23, GOLD);
            g.fill(x + 3, y + 4, x + 4, y + 22, GOLD);
            g.fill(x + 22, y + 4, x + 23, y + 22, GOLD);
        }
        gauge(shown, g, x + 3, y + 23, 20, dt);
    }

    private static ResourceLocation slotTexture(String element) {
        String key = SpectrobeType.byKey(element, SpectrobeType.CORONA).key();
        return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/hud/slot_krawl_" + key + ".png");
    }

    private static void icon(GuiGraphics g, Minecraft mc, S2CRaidKrawls.Krawl k, int x, int y) {
        var icon = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/krawl_icons/" + k.key() + ".png");
        if (mc.getResourceManager().getResource(icon).isEmpty()) return;
        var info = HudPortraits.info(icon);
        g.blit(icon, x + 5 + (17 - info.width()) / 2 - info.x0(), y + 5 + (17 - info.height()) / 2 - info.y0(), 0, 0, 16, 16, 16, 16);
    }

    /** A framed 5px HP gauge that eases down, with a pale trail of recent damage. */
    private static void gauge(Shown shown, GuiGraphics g, int gx, int gy, int gw, float dt) {
        var k = shown.krawl;
        int barW = gw - 2;
        g.fill(gx, gy, gx + gw, gy + 5, 0xff2a1a36);
        g.fill(gx + 1, gy + 1, gx + gw - 1, gy + 4, 0xff120a18);
        float frac = Mth.clamp(k.health() / Math.max(1, k.maxHealth()), 0, 1);
        long now = System.currentTimeMillis();
        if (shown.hp < 0) shown.hp = shown.trail = shown.lastHp = frac;
        if (frac < shown.lastHp) shown.trailHold = now + 450;
        shown.lastHp = frac;
        shown.hp = ease(shown.hp, frac, dt, .08f);
        if (frac >= shown.trail) shown.trail = frac;
        else if (now >= shown.trailHold) shown.trail = ease(shown.trail, frac, dt, .14f);
        int filled = Math.round(barW * shown.hp), trailed = Math.round(barW * Math.max(shown.trail, shown.hp));
        float f = shown.hp;
        int top = f > .5f ? 0xff78e678 : f > .25f ? 0xffffdc5a : 0xffff6e64;
        int bottom = f > .5f ? 0xff46be50 : f > .25f ? 0xffdcaa28 : 0xffd23c3c;
        if (trailed > filled) {
            g.fill(gx + 1 + filled, gy + 1, gx + 1 + trailed, gy + 3, 0xfffff0e0);
            g.fill(gx + 1 + filled, gy + 3, gx + 1 + trailed, gy + 4, 0xffe6c8b4);
        }
        if (filled > 0) {
            g.fill(gx + 1, gy + 1, gx + 1 + filled, gy + 3, top);
            g.fill(gx + 1, gy + 3, gx + 1 + filled, gy + 4, bottom);
        }
    }

    private static int rowWidth(java.util.List<Shown> row) {
        int sum = 0, count = 0;
        for (var shown : row) {
            int w = Math.round(shown.width);
            if (w <= 0) continue;
            sum += w;
            count++;
        }
        return sum + Math.max(0, count - 1) * GAP;
    }

    private static void drawPanel(GuiGraphics g, Minecraft mc, Shown shown, int x, int y, float dt) {
        var k = shown.krawl;
        int e = WIDTH - 63, end = 53 + e;
        g.blit(PANEL, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        g.blit(SpectrobeHudOverlay.slot(k.element(), false), x + WIDTH - CAP + 2, y + 3, 24, 3, 4, 5, 31, 30);
        icon(g, mc, k, x, y);
        String name = mc.font.plainSubstrByWidth(Component.translatable("entity.spectrobesreforged." + k.key()).getString(), 26 + e);
        g.drawString(mc.font, name, x + 26 + (28 + e - mc.font.width(name) + 1) / 2, y + 5, k.leader() ? GOLD : 0xffffffff, true);

        // HP: the gauge on the labelled row, the exact value right after it.
        String hp = Mth.ceil(k.health()) + "/" + Mth.ceil(k.maxHealth());
        int label = 4 * hp.length() - 1;
        gauge(shown, g, x + 33, y + 15, end - 33 + 1 - label - 3, dt);
        // digits() draws on row 24 of the panel; 8 rows up puts it beside the gauge.
        SpectrobeHudOverlay.digits(g, hp, x + end + 1 - label, label, y - 8, false);
    }
}
