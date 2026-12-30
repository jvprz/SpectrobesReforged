package com.jvprz.spectrobesreforged.client.hud;

import com.jvprz.spectrobesreforged.client.ui.UiSounds;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.feature.scanner.ClientScanCooldown;
import com.jvprz.spectrobesreforged.client.feature.team.ClientCombat;
import com.jvprz.spectrobesreforged.client.feature.team.ClientTeamSelection;
import com.jvprz.spectrobesreforged.client.screen.HudLayoutScreen;
import com.jvprz.spectrobesreforged.client.ui.HealthBar;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * The Prizmod HUD, drawn from the hand-made pieces in art/hud (see build_textures.py): one row with the adult team,
 * where the selected member unfolds into a wide panel (unlabelled, OUT when it is out, KO when it fainted), and the child
 * panel (an empty, darker one when no child is equipped)
 * above the row in the bottom corners or below it in the top ones. The team keys slide the selection along the row.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class SpectrobeHudOverlay {

    private SpectrobeHudOverlay() {}

    /** Piece sizes in HUD pixels (the sheet's own pixels). */
    public static final int SLOT = 31, PANEL = 63, HEIGHT = 30, GAP = 1, MARGIN = 2;
    /** Right end of the wide panel (gem socket and notch), kept whole while the panel folds and unfolds. */
    private static final int CAP = 9;
    /** Battle card: as wide as a battle row, four team slots and the selected wide panel. */
    public static final int BATTLE = 4 * SLOT + PANEL + 4 * GAP;
    /** Battle mode lingers this long after the last Krawl nearby, so it does not flicker between fights. */
    private static final long BATTLE_HOLD_MS = 3000;
    /** Vanilla hotbar, hearts and hunger: the HUD rises above them when a bottom corner would cover them. */
    private static final int HOTBAR_HALF_WIDTH = 91, HOTBAR_CLEARANCE = 50;

    private static final ResourceLocation CHILD = texture("child"), CHILD_EMPTY = texture("child_empty"), DIGITS = texture("digits"), EMPTY = texture("slot_empty"),
        PANEL_SEL = texture("panel_sel"), PANEL_OUT = texture("panel_out"), PANEL_KO = texture("panel_ko"),
        PANEL_BATTLE = texture("panel_battle");
    private static final int DIGITS_WIDTH = 44, DIGITS_HEIGHT = 21, SLASH = 10;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/hud/" + name + ".png");
    }

    static ResourceLocation slot(String element, boolean fainted) {
        String key = SpectrobeType.byKey(element, SpectrobeType.CORONA).key();
        return texture("slot_" + key + (fainted ? "_fainted" : ""));
    }

    /** What one team slot shows. */
    public record Member(
        String species, int color, String element, int level, int health, boolean fainted, boolean out, int hpCur, int hpMax,
        java.util.UUID id, int part
    ) {}

    public record Child(String species, int color, String element, int level, int range) {}

    /** Where the HUD sits on screen, in GUI coordinates, and the HUD-pixel scale it is drawn at. */
    public record Box(float x, float y, int width, int height, float scale, boolean right, boolean bottom) {}

    // Folding animation: each slot's current width eases towards SLOT or PANEL.
    private static final float[] WIDTHS = new float[6];
    private static boolean animated;
    private static long lastFrame;
    /** Seconds since the previous frame, capped; 0 on the first frame (everything starts settled). */
    private static float dt;
    // Battle transitions: how far the battle card has replaced the child panel (0 to 1), and the card swap when
    // another team member comes out mid-fight (the old card slides away while the new one slides in).
    private static float battleAmount;
    private static Member shownFighter, outgoingFighter;
    private static float swap = 1;
    // The card's bars move smoothly: HP eases down with a pale trail of the damage that drains a moment later,
    // and the AT charge eases up, flashing once when it becomes ready.
    private static float hpShown = -1, hpTrail = -1, chargeShown = -1, lastHp = -1, lastCharge = -1;
    private static long trailHoldUntil, readyFlash;
    // Scanner: the portrait flashes briefly when it is ready again.
    private static float lastScan = 1;
    private static long scanFlash;
    // Battle mode: when a Krawl was last near the Spectrobe that is out, and whether the HUD showed it last frame.
    private static long lastFight;
    private static boolean wasBattle;

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (
            !ClientConfig.hudEnabled() ||
            mc.player == null ||
            mc.level == null ||
            mc.options.hideGui ||
            mc.player.isSpectator() ||
            // The HUD belongs to the Prizmod: it shows only while the player carries one.
            !carriesPrizmod(mc) ||
            // Like the vanilla HUD it stays under open screens (blurred behind the pause menu); the layout
            // editor draws its own preview instead.
            mc.screen instanceof HudLayoutScreen ||
            mc.getDebugOverlay().showDebugScreen()
        ) return;
        var team = team();
        var child = child();
        if (team == null && child == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        draw(event.getGuiGraphics(), mc, team, team == null ? -1 : ClientTeamSelection.selected(), child, partial, false);
    }

    private static long carriesCheckedAt = Long.MIN_VALUE;
    private static boolean carries;

    /** Whether the player carries a Prizmod, scanned once per game tick rather than every frame. */
    private static boolean carriesPrizmod(Minecraft mc) {
        long now = mc.level.getGameTime();
        if (now != carriesCheckedAt) {
            carriesCheckedAt = now;
            carries = PrizmodAccess.carries(mc.player);
        }
        return carries;
    }

    /** The adult team as the HUD shows it, or null when the team row is hidden or empty. */
    private static Member[] team() {
        if (!ClientConfig.hudTeam()) return null;
        var members = new Member[6];
        boolean any = false;
        for (int i = 0; i < 6; i++) {
            if (i >= ClientPrizmodState.TEAM.size()) break;
            var entry = ClientPrizmodState.TEAM.get(i);
            if (entry == null || !("ADULT".equalsIgnoreCase(entry.stage()) || "EVOLVED".equalsIgnoreCase(entry.stage()))) continue;
            boolean fainted = entry.hpCur() <= 0;
            int health = HealthBar.percent(entry.hpCur(), entry.hp());
            members[i] = new Member(
                entry.species(), entry.color(), entry.element(), entry.level(), health, fainted,
                ClientCombat.isOut(entry.id()), Math.max(0, entry.hpCur()), Math.max(1, entry.hp()), entry.id(),
                entry.progress().part() == null ? 0 : CustomParts.model(entry.progress().part())
            );
            any = true;
        }
        return any ? members : null;
    }

    private static Child child() {
        var entry = ClientPrizmodState.BABY;
        if (entry == null || !"CHILD".equalsIgnoreCase(entry.stage())) return null;
        return new Child(entry.species(), entry.color(), entry.element(), entry.level(), SyncedGameData.range(entry.species()));
    }

    /** Sample team for the layout editor when the player has none yet. */
    public static void drawPreview(GuiGraphics g, Minecraft mc, float partial) {
        var team = team();
        var child = child();
        int selected = team == null ? 0 : ClientTeamSelection.selected();
        if (team == null && ClientConfig.hudTeam()) team = new Member[] {
            new Member("komanoto", 0, "corona", 14, 72, false, false, 86, 120, null, 1),
            new Member("spikan", 0, "aurora", 12, 100, false, false, 120, 120, null, 0),
            new Member("shakor", 0, "flash", 7, 0, true, false, 0, 100, null, 0), null, null, null
        };
        if (child == null) child = new Child("komainu", 0, "corona", 5, 3);
        draw(g, mc, team, selected, child, partial, true);
    }

    /** The HUD's box for the current settings (the layout editor uses it to drag the HUD). */
    public static Box box(Minecraft mc, boolean preview) {
        var team = team();
        int selected = team == null ? 0 : ClientTeamSelection.selected();
        if (team == null && preview && ClientConfig.hudTeam()) team = new Member[6];
        int row = team == null ? 0 : rowWidth(targets(team, selected, preview, false));
        return place(mc, Math.max(row, PANEL), team != null ? HEIGHT * 2 + GAP : HEIGHT);
    }

    private static Box place(Minecraft mc, int width, int height) {
        int screenW = mc.getWindow().getGuiScaledWidth(), screenH = mc.getWindow().getGuiScaledHeight();
        // Whole screen pixels per HUD pixel, so the pixel art never blurs.
        double gui = mc.getWindow().getGuiScale();
        float scale = (float) (Math.max(1, Math.round(gui * ClientConfig.hudScale())) / gui);
        float w = width * scale, h = height * scale;
        float x = MARGIN + Math.max(0, screenW - 2 * MARGIN - w) * ClientConfig.hudX() / 100f;
        float y = MARGIN + Math.max(0, screenH - 2 * MARGIN - h) * ClientConfig.hudY() / 100f;
        boolean overHotbar = x < screenW / 2f + HOTBAR_HALF_WIDTH && x + w > screenW / 2f - HOTBAR_HALF_WIDTH;
        if (overHotbar && y + h > screenH - HOTBAR_CLEARANCE) y = Math.max(MARGIN, screenH - HOTBAR_CLEARANCE - h);
        // Whole screen pixels, so the pieces stay sharp while the HUD is dragged.
        x = (float) (Math.round(x * gui) / gui);
        y = (float) (Math.round(y * gui) / gui);
        return new Box(x, y, width, height, scale, ClientConfig.hudX() >= 50, ClientConfig.hudY() >= 50);
    }

    /** In battle the Spectrobe that is out leaves the row (width 0); the selection still unfolds to pick the next. */
    private static int[] targets(Member[] team, int selected, boolean preview, boolean battle) {
        var widths = new int[6];
        for (int i = 0; i < 6; i++) {
            if (battle && team[i] != null && team[i].out()) widths[i] = 0;
            else widths[i] = i == selected && (team[i] != null || preview) ? PANEL : SLOT;
        }
        return widths;
    }

    private static int rowWidth(int[] widths) {
        int sum = 0, shown = 0;
        for (int w : widths) if (w > 0) {
            sum += w;
            shown++;
        }
        return sum + Math.max(0, shown - 1) * GAP;
    }

    /** The team member that is out, or null. */
    private static Member fighter(Member[] team) {
        if (team != null) for (var member : team) if (member != null && member.out()) return member;
        return null;
    }

    /** A Spectrobe is out and a Krawl was near it in the last few seconds. */
    private static boolean inBattle(Member[] team) {
        if (fighter(team) == null) return false;
        long now = System.currentTimeMillis();
        if (ClientCombat.ready()) lastFight = now;
        return lastFight > 0 && now - lastFight < BATTLE_HOLD_MS;
    }

    private static void draw(GuiGraphics g, Minecraft mc, Member[] team, int selected, Child child, float partial, boolean preview) {
        tickClock();
        boolean battle = !preview && inBattle(team);
        if (!preview && battle != wasBattle) {
            UiSounds.play(battle ? "hud.battle_in" : "hud.battle_out", .35F);
            wasBattle = battle;
        }
        trackFighter(battle ? fighter(team) : null);
        battleAmount = preview ? 0 : ease(battleAmount, battle ? 1 : 0, .06f, .01f);
        int[] widths = team == null ? null : animate(targets(team, selected, preview, battle));
        int row = widths == null ? 0 : rowWidth(widths);
        // Above the row: the battle card while fighting, otherwise the child panel (the empty one without a child).
        int top = battleAmount > 0 ? BATTLE : PANEL;
        var box = place(mc, Math.max(row, top), team != null ? HEIGHT * 2 + GAP : HEIGHT);
        g.pose().pushPose();
        g.pose().translate(box.x(), box.y(), 0);
        g.pose().scale(box.scale(), box.scale(), 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int rowY = box.bottom() ? HEIGHT + GAP : 0;
        int childY = team != null && !box.bottom() ? HEIGHT + GAP : 0;
        if (team != null) {
            int x = box.right() ? box.width() - row : 0;
            for (int i = 0; i < 6; i++) {
                int w = widths[i];
                if (w <= 0) continue;
                if (w < SLOT) {
                    // Leaving the row: the slot is cut away from its right side as the gap closes.
                    scissor(g, x, rowY, x + w, rowY + HEIGHT);
                    drawMember(g, mc, team[i], SLOT, x, rowY, preview);
                    unscissor(g);
                } else drawMember(g, mc, team[i], w, x, rowY, preview);
                x += w + GAP;
            }
        }
        drawTop(g, mc, box, child, childY, partial);
        g.pose().popPose();
        if (!preview) RaidAlliesOverlay.draw(g, mc, box);
        RenderSystem.disableBlend();
    }

    /** Eases every slot towards its target width; about a fifth of a second, instant with reduced motion. */
    private static void tickClock() {
        long now = System.nanoTime();
        dt = animated ? Math.min(.1f, (now - lastFrame) / 1e9f) : 0;
        lastFrame = now;
    }

    /** Moves {@code current} towards {@code target} with a time constant {@code tau} (seconds); snaps when close. */
    private static float ease(float current, float target, float tau, float snap) {
        if (!animated || ClientConfig.reducedMotion()) return target;
        float next = current + (target - current) * (1 - (float) Math.exp(-dt / tau));
        return Math.abs(target - next) < snap ? target : next;
    }

    private static int[] animate(int[] targets) {
        float k = ClientConfig.reducedMotion() || !animated ? 1 : 1 - (float) Math.exp(-dt / .055f);
        animated = true;
        var widths = new int[6];
        for (int i = 0; i < 6; i++) {
            WIDTHS[i] += (targets[i] - WIDTHS[i]) * k;
            if (Math.abs(targets[i] - WIDTHS[i]) < .5f) WIDTHS[i] = targets[i];
            widths[i] = Math.round(WIDTHS[i]);
        }
        return widths;
    }

    private static void drawMember(GuiGraphics g, Minecraft mc, Member member, int width, int x, int y, boolean preview) {
        if (member == null) {
            g.blit(EMPTY, x, y, 0, 0, SLOT, HEIGHT, SLOT, HEIGHT);
            return;
        }
        if (width <= SLOT) {
            g.blit(slot(member.element(), member.fainted()), x, y, 0, 0, SLOT, HEIGHT, SLOT, HEIGHT);
        } else {
            var panel = member.fainted() ? PANEL_KO : member.out() ? PANEL_OUT : PANEL_SEL;
            // Left part plus the right cap: the panel unfolds from the slot's size like a nine-slice.
            g.blit(panel, x, y, 0, 0, width - CAP, HEIGHT, PANEL, HEIGHT);
            g.blit(panel, x + width - CAP, y, PANEL - CAP, 0, CAP, HEIGHT, PANEL, HEIGHT);
            // The element gem, taken from the matching slot, in the panel's socket.
            g.blit(slot(member.element(), false), x + width - CAP + 2, y + 3, 24, 3, 4, 5, SLOT, HEIGHT);
            scissor(g, x, y, x + width - CAP, y + HEIGHT);
            name(g, mc, member.species(), x, y);
            // The OUT and KO panels print their label in that spot: the part goes after it there.
            if (member.part() > 0) partLabel(g, member.part() == 1, x + (member.fainted() ? 35 : member.out() ? 39 : 27), y + 16);
            digits(g, String.format(Locale.ROOT, "%03d", member.health()), x + 32, 22, y, member.fainted());
            unscissor(g);
            if (member.out() && ClientCombat.ready()) cooldown(g, x, y, 1 - ClientCombat.abilityReady());
        }
        portrait(g, member.species(), member.color(), x, y, member.fainted());
        digits(g, String.format(Locale.ROOT, "%02d", Mth.clamp(member.level(), 0, 99)), x + 9, 13, y, false);
    }

    private static void drawChild(GuiGraphics g, Minecraft mc, Child child, int x, int y, float partial) {
        g.blit(CHILD, x, y, 0, 0, PANEL, HEIGHT, PANEL, HEIGHT);
        g.blit(slot(child.element(), false), x + PANEL - CAP + 2, y + 3, 24, 3, 4, 5, SLOT, HEIGHT);
        portrait(g, child.species(), child.color(), x, y, false);
        name(g, mc, child.species(), x, y);
        digits(g, String.format(Locale.ROOT, "%02d", Mth.clamp(child.level(), 0, 99)), x + 9, 13, y, false);
        int range = Mth.clamp(child.range(), 0, 9);
        g.blit(DIGITS, x + 47, y + 19, range * 4, 16, 3, 5, DIGITS_WIDTH, DIGITS_HEIGHT);
        // Scanner recharge: the vanilla item-cooldown veil over the portrait, then a short flash when it is ready.
        float ready = ClientScanCooldown.ready(partial);
        if (ready >= 1 && lastScan < 1) scanFlash = System.currentTimeMillis();
        lastScan = ready;
        if (ready < 1) cooldown(g, x, y, 1 - ready);
        long since = System.currentTimeMillis() - scanFlash;
        if (since < 300 && !ClientConfig.reducedMotion()) {
            int alpha = (int) (150 * (1 - since / 300f));
            g.fill(x + 4, y + 4, x + 22, y + 22, alpha << 24 | 0xffffff);
        }
    }

    /** Follows which team member is out in battle; a different one starts the card swap. */
    private static void trackFighter(Member now) {
        if (now == null) return; // keep the last one, so the card can slide away when the fight ends
        boolean same = shownFighter != null && java.util.Objects.equals(shownFighter.id(), now.id());
        if (!same) {
            // A swap only mid-fight; entering battle uses the slide from the child panel instead.
            if (shownFighter != null && battleAmount > .99f) {
                outgoingFighter = shownFighter;
                swap = 0;
            }
            // The new card's bars start where its values are.
            hpShown = hpTrail = chargeShown = lastHp = lastCharge = -1;
        }
        shownFighter = now;
        swap = ease(swap, 1, .06f, .01f);
        if (swap >= 1) outgoingFighter = null;
    }

    /**
     * The band above the row (below it in the top corners). Entering battle, the child panel slides towards the
     * row and out of the band while the battle card slides in from the same side; a new fighter mid-fight does
     * the same with the old and new cards. Everything is clipped to the band, so nothing crosses the row.
     */
    private static void drawTop(GuiGraphics g, Minecraft mc, Box box, Child child, int y, float partial) {
        int dir = box.bottom() ? 1 : -1, travel = HEIGHT + GAP;
        boolean clip = battleAmount > 0 && battleAmount < 1 || swap < 1;
        if (clip) scissor(g, 0, y, box.width(), y + HEIGHT);
        if (battleAmount < 1) {
            int x = box.right() ? box.width() - PANEL : 0, dy = Math.round(dir * travel * battleAmount);
            if (child != null) drawChild(g, mc, child, x, y + dy, partial);
            else g.blit(CHILD_EMPTY, x, y + dy, 0, 0, PANEL, HEIGHT, PANEL, HEIGHT);
        }
        if (battleAmount > 0 && shownFighter != null) {
            int x = box.right() ? box.width() - BATTLE : 0, enter = Math.round(dir * travel * (1 - battleAmount));
            if (outgoingFighter != null) drawBattle(g, mc, outgoingFighter, x, y + enter + Math.round(dir * travel * swap), false);
            drawBattle(g, mc, shownFighter, x, y + enter + Math.round(dir * travel * (1 - swap)), true);
        }
        if (clip) unscissor(g);
    }

    /**
     * The Spectrobe that is out, while fighting: the wide panel stretched over the row, with the full name, LV, the
     * AT charge (yellow; brighter with light stripes running along it once R can unleash the ability) and the HP
     * bar with the exact value.
     */
    private static void drawBattle(GuiGraphics g, Minecraft mc, Member m, int x, int y, boolean live) {
        if (m == null) return;
        int w = BATTLE, e = w - PANEL;
        g.blit(PANEL_BATTLE, x, y, 0, 0, w, HEIGHT, w, HEIGHT);
        g.blit(slot(m.element(), false), x + w - CAP + 2, y + 3, 24, 3, 4, 5, SLOT, HEIGHT);
        portrait(g, m.species(), m.color(), x, y, false);
        String name = mc.font.plainSubstrByWidth(SpectrobeNames.name(m.species(), false).getString(), 26 + e);
        g.drawString(mc.font, name, x + 26 + (28 + e - mc.font.width(name) + 1) / 2, y + 5, 0xffffffff, true);
        digits(g, String.format(Locale.ROOT, "%02d", Mth.clamp(m.level(), 0, 99)), x + 9, 13, y, false);

        // HP: a framed 5px gauge like AT's, lined up under it, with the exact value after it.
        int end = 53 + e;
        String hp = Math.min(m.hpCur(), 9999) + "/" + Math.min(m.hpMax(), 9999);
        int label = 4 * hp.length() - 1;
        int hx = x + 35, hy = y + 23, hw = end - 35 + 1 - label - 3, barW = hw - 2;
        g.fill(hx, hy, hx + hw, hy + 5, 0xff3b3b3b);
        g.fill(hx + 1, hy + 1, hx + hw - 1, hy + 4, 0xe6141414);
        float frac = HealthBar.fraction(m.hpCur(), m.hpMax());
        float shown = frac, trail = frac;
        if (live) {
            long now = System.currentTimeMillis();
            if (hpShown < 0) hpShown = hpTrail = lastHp = frac;
            // Each new hit holds the trail a little longer before it drains.
            if (frac < lastHp) trailHoldUntil = now + 450;
            lastHp = frac;
            hpShown = ease(hpShown, frac, .08f, .002f);
            // The damage trail waits a moment, then drains; healing moves it up at once.
            if (frac >= hpTrail) hpTrail = frac;
            else if (now >= trailHoldUntil) hpTrail = ease(hpTrail, frac, .14f, .002f);
            shown = hpShown;
            trail = Math.max(hpTrail, shown);
        }
        int filled = Math.round(barW * shown), trailed = Math.round(barW * trail);
        int top = shown > .5f ? 0xff78e678 : shown > .25f ? 0xffffdc5a : 0xffff6e64;
        int bottom = shown > .5f ? 0xff46be50 : shown > .25f ? 0xffdcaa28 : 0xffd23c3c;
        if (trailed > filled) {
            g.fill(hx + 1 + filled, hy + 1, hx + 1 + trailed, hy + 3, 0xfffff0e0);
            g.fill(hx + 1 + filled, hy + 3, hx + 1 + trailed, hy + 4, 0xffe6c8b4);
        }
        if (filled > 0) {
            g.fill(hx + 1, hy + 1, hx + 1 + filled, hy + 3, top);
            g.fill(hx + 1, hy + 3, hx + 1 + filled, hy + 4, bottom);
        }
        digits(g, hp, x + end + 1 - label, label, y, false);

        // AT: the ability's charge, filled by the player's hits.
        int gx = x + 35, gy = y + 15, gw = 53 + e - 35 + 1;
        g.fill(gx, gy, gx + gw, gy + 5, 0xff3b3b3b);
        g.fill(gx + 1, gy + 1, gx + gw - 1, gy + 4, 0xe6141414);
        float actual = Mth.clamp(ClientCombat.abilityReady(), 0, 1), charge = actual;
        if (live) {
            if (chargeShown < 0) chargeShown = lastCharge = actual;
            // Fills smoothly with each hit; empties quicker when the ability is used.
            if (actual >= 1 && lastCharge < 1) {
                readyFlash = System.currentTimeMillis();
                UiSounds.play("hud.ability_ready", .4F);
            }
            lastCharge = actual;
            chargeShown = ease(chargeShown, actual, actual < chargeShown ? .05f : .1f, .003f);
            charge = chargeShown;
        }
        boolean ready = charge >= 1;
        int n = Math.round((gw - 2) * charge);
        if (n > 0) {
            g.fill(gx + 1, gy + 1, gx + 1 + n, gy + 3, ready ? 0xffffde50 : 0xffe1c83c);
            g.fill(gx + 1, gy + 3, gx + 1 + n, gy + 4, ready ? 0xffe6aa28 : 0xffbe911e);
        }
        if (ready) {
            // Light stripes leaning like "/", sliding along the full gauge.
            int t = ClientConfig.reducedMotion() ? 0 : (int) (System.currentTimeMillis() / 80 % 9);
            for (int row = 0; row < 3; row++)
                for (int i = Math.floorMod(t - row, 9); i < n; i += 9) {
                    int to = Math.min(n, i + 2);
                    g.fill(gx + 1 + i, gy + 1 + row, gx + 1 + to, gy + 2 + row, 0xfffffabe);
                }
        }
        // A short white flash over the gauge the moment it becomes ready.
        long since = System.currentTimeMillis() - readyFlash;
        if (live && since < 300 && !ClientConfig.reducedMotion())
            g.fill(gx + 1, gy + 1, gx + gw - 1, gy + 4, (int) (200 * (1 - since / 300f)) << 24 | 0xffffff);
    }

    /** GuiGraphics.enableScissor ignores the pose in 1.21.1, so the HUD's translate and scale are applied here. */
    static void scissor(GuiGraphics g, int x0, int y0, int x1, int y1) {
        var matrix = g.pose().last().pose();
        var a = matrix.transformPosition(new org.joml.Vector3f(x0, y0, 0));
        var b = matrix.transformPosition(new org.joml.Vector3f(x1, y1, 0));
        g.enableScissor(Mth.floor(a.x()), Mth.floor(a.y()), Mth.ceil(b.x()), Mth.ceil(b.y()));
        blend();
    }

    /** Ends a {@link #scissor}; see {@link #blend()}. */
    static void unscissor(GuiGraphics g) {
        g.disableScissor();
        blend();
    }

    /**
     * Changing the scissor flushes the batched text and fills, and their render types switch blending off when they
     * finish. The panels are blitted straight away with the current state, so without this every panel drawn after
     * the first scissor (the selected member's name) lost its transparency.
     */
    static void blend() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /**
     * Vanilla item cooldown (ender pearls, shields): a translucent white veil that shrinks downwards. It covers the
     * whole 18x18 portrait well at (4,4), its inner shadow included, so it lines up with the well's edges.
     */
    private static void cooldown(GuiGraphics g, int x, int y, float left) {
        int h = Mth.ceil(18 * Mth.clamp(left, 0, 1));
        if (h > 0) g.fill(x + 4, y + 22 - h, x + 22, y + 22, 0x7fffffff);
    }

    /** The portrait well is 17x17 at (5,5); the icon is centred by its drawn pixels. */
    private static void portrait(GuiGraphics g, String species, int color, int x, int y, boolean gray) {
        if (!SpectrobeIcons.exists(species, color)) return;
        var icon = SpectrobeIcons.icon(species, color);
        var info = HudPortraits.info(icon);
        int px = x + 5 + (17 - info.width()) / 2 - info.x0(), py = y + 5 + (17 - info.height()) / 2 - info.y0();
        g.blit(gray ? info.gray() : icon, px, py, 0, 0, 16, 16, 16, 16);
    }

    // 3x4 letters drawn like the panel's LV and HP labels: a light top half and a darker bottom half.
    private static final java.util.Map<Character, String[]> TINY = java.util.Map.of(
        'A', new String[] {".#.", "#.#", "###", "#.#"}, 'T', new String[] {"###", ".#.", ".#.", ".#."},
        'K', new String[] {"#.#", "##.", "#.#", "#.#"}, 'D', new String[] {"##.", "#.#", "#.#", "##."},
        'E', new String[] {"###", "##.", "#..", "###"}, 'F', new String[] {"###", "##.", "#..", "#.."}
    );

    /** The worn upgrade under the name: ATK in red for the attack part, DEF in orange for the defense part. */
    private static void partLabel(GuiGraphics g, boolean attack, int x, int y) {
        int light = attack ? 0xffff4a3a : 0xffff9d20, dark = attack ? 0xffcc2a1e : 0xffd27410;
        for (char c : (attack ? "ATK" : "DEF").toCharArray()) {
            var rows = TINY.get(c);
            for (int j = 0; j < 4; j++)
                for (int i = 0; i < 3; i++)
                    if (rows[j].charAt(i) == '#') g.fill(x + i, y + j, x + i + 1, y + j + 1, j < 2 ? light : dark);
            x += 4;
        }
    }

    /** First three letters of the name, centred in the name box (26,4 28x9) with Minecraft's font and shadow. */
    private static void name(GuiGraphics g, Minecraft mc, String species, int x, int y) {
        String name = SpectrobeNames.name(species, false).getString().replaceAll("[^\\p{L}]", "");
        name = name.substring(0, Math.min(3, name.length())).toUpperCase(Locale.ROOT);
        g.drawString(mc.font, name, x + 26 + (28 - mc.font.width(name) + 1) / 2, y + 5, 0xffffffff, true);
    }

    /** 3x4 digits centred on a bar (rows 24-27), ice blue or red, each with a dark shadow one pixel down-right. */
    static void digits(GuiGraphics g, String text, int barX, int barWidth, int y, boolean red) {
        int x = barX + (barWidth - (4 * text.length() - 1)) / 2;
        int row = red ? 4 : 0;
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                int d = c == '/' ? SLASH : c - '0';
                if (d < 0 || d > SLASH) continue;
                int dx = pass == 0 ? 1 : 0;
                g.blit(DIGITS, x + i * 4 + dx, y + 24 + dx, d * 4, pass == 0 ? 8 + row : row, 3, 4, DIGITS_WIDTH, DIGITS_HEIGHT);
            }
    }
}
