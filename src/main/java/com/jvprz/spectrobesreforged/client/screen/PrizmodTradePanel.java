package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.client.feature.prizmod.*;
import com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationHolo;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.network.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The trade tab, drawn inside the Prizmod panel so opening it never closes the server container. Coordinates are
 * relative to the panel's corner: wells for the content, hologram plates along the bottom.
 */
public final class PrizmodTradePanel {
    private static final int W = 366, BOTTOM = 204, LIST_ROWS = 6;
    private final Runnable close;
    private final List<Button> buttons = new ArrayList<>();
    private boolean choosing;
    private int page, x = Integer.MIN_VALUE, y;
    private long seen = -1;

    public PrizmodTradePanel(Runnable close) {
        this.close = close;
        send(C2SPrizmodTrade.LIST, null, null);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.trade." + key, args);
    }

    private static Component species(String key) {
        return Component.translatableWithFallback("spectrobesreforged.spectrobe." + key, key);
    }

    private void send(int action, UUID target, UUID offer) {
        var s = ClientTradeState.state;
        PacketDistributor.sendToServer(new C2SPrizmodTrade(action, target == null ? C2SPrizmodTrade.NONE : target,
            s == null ? C2SPrizmodTrade.NONE : s.session(), s == null ? 0 : s.revision(),
            offer == null ? C2SPrizmodTrade.NONE : offer));
    }

    private void showOffers() {
        choosing = false;
        seen = -1;
    }

    public void back() {
        var state = ClientTradeState.state;
        if (choosing && state != null && state.phase() == 3) showOffers();
        else close();
    }

    public void close() {
        var s = ClientTradeState.state;
        if (s != null && s.phase() >= 1 && s.phase() <= 3) send(C2SPrizmodTrade.CANCEL, null, null);
        choosing = false;
        close.run();
    }

    /** The trade partner's name for the Prizmod's title row, once there is one. */
    public Component partner() {
        var s = ClientTradeState.state;
        return s == null || s.phase() < 1 || s.partner() == null || s.partner().isBlank() ? null : Component.literal(s.partner());
    }

    private Button button(Component label, int bx, int by, int bw, Runnable action) {
        var button = ExcavationHolo.button(Minecraft.getInstance().font, label, x + bx, y + by, bw, 16, b -> action.run());
        buttons.add(button);
        return button;
    }

    private Button button(String key, int bx, int by, int bw, Runnable action) {
        return button(text(key), bx, by, bw, action);
    }

    private void rebuild(int left, int top) {
        var mc = Minecraft.getInstance();
        var s = ClientTradeState.state;
        x = left;
        y = top;
        seen = ClientTradeState.revision;
        if (s != null && s.phase() != 3) choosing = false;
        buttons.clear();
        if (s == null) return;
        if (s.phase() == 3 && choosing) {
            button("offers", 10, BOTTOM, 138, this::showOffers);
            button("cancel", W - 148, BOTTOM, 138, this::close);
        } else if (s.phase() >= 1 && s.phase() <= 3) button("cancel", 10, BOTTOM, 170, this::close);
        if (s.phase() == 0) {
            int pages = Math.max(1, (s.nearby().size() + LIST_ROWS - 1) / LIST_ROWS);
            page = Math.min(page, pages - 1);
            int start = page * LIST_ROWS;
            for (int i = start; i < Math.min(start + LIST_ROWS, s.nearby().size()); i++) {
                var peer = s.nearby().get(i);
                button(Component.literal(peer.name()), 20, 56 + (i - start) * 20, W - 40,
                    () -> send(C2SPrizmodTrade.INVITE, peer.id(), null));
            }
            button("refresh", W - 100, BOTTOM, 90, () -> send(C2SPrizmodTrade.LIST, null, null));
            if (pages > 1) button("next", W / 2 - 40, BOTTOM, 80, () -> {
                page = (page + 1) % pages;
                seen = -1;
            });
        } else if (s.phase() == 2) button("accept", W - 130, BOTTOM, 120, () -> send(C2SPrizmodTrade.ACCEPT, null, null));
        else if (s.phase() == 3 && choosing) {
            var box = ClientPrizmodState.BOX;
            int last = Math.max(0, (box.size() - 1) / LIST_ROWS);
            page = Math.min(page, last);
            int start = page * LIST_ROWS;
            for (int i = start; i < Math.min(start + LIST_ROWS, box.size()); i++) {
                var entry = box.get(i);
                boolean favorite = ClientPrizmodState.layout.favorites().contains(entry.id());
                var label = Component.literal(mc.font.plainSubstrByWidth((favorite ? "★ " : "") + species(entry.species()).getString()
                    + " · " + text("level", entry.level(), entry.color()).getString(), W - 50));
                var offerButton = button(label, 20, 30 + (i - start) * 22, W - 40, () -> {
                    send(C2SPrizmodTrade.OFFER, null, entry.id());
                    showOffers();
                });
                offerButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    text("stats", entry.hpCur(), entry.hp(), entry.atk(), entry.def()).getString() + "\n" +
                    text("origin", entry.progress().awakenedByName().isBlank() ? text("unknown")
                        : Component.literal(entry.progress().awakenedByName())).getString()
                    + (favorite ? "\n" + text("favorite_locked").getString() : ""))));
                // Favorites cannot be offered; the server checks it again.
                offerButton.active = !favorite;
            }
            button("previous", 10, 180, 84, () -> {
                page = Math.max(0, page - 1);
                seen = -1;
            });
            button("next", W - 94, 180, 84, () -> {
                page = Math.min(last, page + 1);
                seen = -1;
            });
        } else if (s.phase() == 3) {
            button("choose", 10, 180, 170, () -> {
                choosing = true;
                page = 0;
                seen = -1;
            });
            if (s.own() != null && s.other() != null) {
                boolean finalStep = s.ownReady() && s.otherReady();
                var step = button(finalStep ? "confirm" : "ready", 186, BOTTOM, 170,
                    () -> send(finalStep ? C2SPrizmodTrade.CONFIRM : C2SPrizmodTrade.READY, null, null));
                step.active = finalStep ? !s.ownConfirmed() : !s.ownReady();
            }
        }
    }

    public boolean mouseClicked(double mx, double my, int key) {
        for (var b : buttons) if (b.mouseClicked(mx, my, key)) return true;
        return true;
    }

    /** Draws the trade inside the Prizmod panel whose corner is {@code left}, {@code top}. */
    public void render(GuiGraphics g, int left, int top, int mx, int my, float partial) {
        var mc = Minecraft.getInstance();
        var s = ClientTradeState.state;
        if (seen != ClientTradeState.revision || x != left || y != top) rebuild(left, top);
        if (s == null) {
            ExcavationHolo.well(g, x + 10, y + 24, W - 20, 174);
            ExcavationHolo.centered(g, mc.font, text("loading"), x + W / 2, y + 100, ExcavationHolo.LIT);
        } else if (s.phase() == 3 && !choosing) {
            ExcavationHolo.well(g, x + 10, y + 24, 170, 150);
            ExcavationHolo.well(g, x + 186, y + 24, 170, 150);
            offer(g, s.own(), text("you"), x + 17, y + 30, 156, s.ownReady(), s.ownConfirmed());
            offer(g, s.other(), Component.literal(s.partner()), x + 193, y + 30, 156, s.otherReady(), s.otherConfirmed());
            var hint = mc.font.split(text("two_steps"), 164);
            int hy = y + (hint.size() > 1 ? 180 : 184);
            for (var line : hint) {
                g.drawString(mc.font, line, x + 271 - mc.font.width(line) / 2, hy, ExcavationHolo.LIT, false);
                hy += 9;
            }
        } else {
            ExcavationHolo.well(g, x + 10, y + 24, W - 20, s.phase() == 3 ? 150 : 174);
            if (!choosing) {
                String key = switch (s.phase()) {
                    case 0 -> s.nearby().isEmpty() ? "no_players" : "nearby";
                    case 1 -> "waiting";
                    case 2 -> "incoming";
                    case 4 -> "complete";
                    default -> "cancelled";
                };
                g.drawWordWrap(mc.font, text(key, s.partner()), x + 16, y + 30, W - 32, ExcavationHolo.TEXT);
                if (s.phase() == 0 && !s.message().isEmpty())
                    g.drawString(mc.font, text(s.message()), x + 16, y + 42, ExcavationHolo.AMBER, false);
            }
        }
        for (var b : buttons) b.render(g, mx, my, partial);
    }

    private void offer(GuiGraphics g, S2CPrizmodSnapshot.Entry e, Component owner, int px, int py, int width, boolean ready,
        boolean confirmed) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, Component.literal(font.plainSubstrByWidth(owner.getString(), width)), px, py, 0xff9cdbf7, false);
        if (e == null) {
            g.drawWordWrap(font, text("empty"), px, py + 18, width, ExcavationHolo.DIM);
            return;
        }
        g.blit(SpectrobeIcons.icon(e.species(), e.color()), px, py + 13, 0, 0, 16, 16, 16, 16);
        ExcavationHolo.text(g, font, species(e.species()), px + 20, py + 17, ExcavationHolo.TEXT);
        var lines = List.of(text("level", e.level(), e.color()),
            text("stats", e.hpCur(), e.hp(), e.atk(), e.def()),
            text("origin", e.progress().awakenedByName().isBlank() ? text("unknown") : Component.literal(e.progress().awakenedByName())),
            text("quality", e.progress().quality() < 0 ? text("unknown") : Component.literal(e.progress().quality() + "%"),
                e.progress().crown() ? text("yes") : text("no")));
        int row = py + 36;
        for (var line : lines) {
            var wrapped = font.split(line, width);
            g.drawWordWrap(font, line, px, row, width, ExcavationHolo.TEXT);
            row += wrapped.size() * 10 + 4;
        }
        g.drawString(font, text(confirmed ? "confirmed" : ready ? "is_ready" : "review"), px, y + 160,
            confirmed || ready ? 0xff4fbf7d : ExcavationHolo.AMBER, false);
    }
}
