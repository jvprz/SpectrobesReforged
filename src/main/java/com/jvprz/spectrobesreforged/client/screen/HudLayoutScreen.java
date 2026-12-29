package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.client.hud.SpectrobeHudOverlay;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Resolution-independent drag-and-scroll layout editor with a persistent preview. */
public final class HudLayoutScreen extends Screen {

    private final Screen parent;
    private boolean dragging;
    private int toolbarOffset;
    private double grabX, grabY;

    public HudLayoutScreen(Screen parent) {
        super(ModSettingsScreen.label("hud"));
        this.parent = parent;
    }

    /** The HUD's own box, so dragging grabs exactly what is drawn. */
    private SpectrobeHudOverlay.Box box() {
        return SpectrobeHudOverlay.box(minecraft, true);
    }

    private float panelWidth() {
        return box().width() * box().scale();
    }

    private float panelHeight() {
        return box().height() * box().scale();
    }

    private float x() {
        return box().x();
    }

    private float y() {
        return box().y();
    }

    private static final int[][] CORNERS = { { 0, 100 }, { 100, 100 }, { 0, 0 }, { 100, 0 } };
    private static final String[] CORNER_KEYS = { "bottom_left", "bottom_right", "top_left", "top_right" };

    /** The corner the HUD is nearest to; the child sits above the team row in the bottom ones. */
    private static int corner() {
        return (ClientConfig.hudY() >= 50 ? 0 : 2) + (ClientConfig.hudX() >= 50 ? 1 : 0);
    }

    @Override
    protected void init() {
        toolbarOffset = 0;
        int cx = width / 2;
        addRenderableWidget(
            Button.builder(cornerLabel(), b -> {
                int next = (corner() + 1) % CORNERS.length;
                ClientConfig.HUD_X.set(CORNERS[next][0]);
                ClientConfig.HUD_Y.set(CORNERS[next][1]);
                ClientConfig.SPEC.save();
                b.setMessage(cornerLabel());
            })
                .bounds(cx - 155, height - 102, 150, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(Component.literal("−"), b -> resizeHud(-1))
                .bounds(cx + 5, height - 102, 70, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(Component.literal("+"), b -> resizeHud(1))
                .bounds(cx + 85, height - 102, 70, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(Component.translatable("spectrobesreforged.configuration.hudEnabled"), b -> {
                ClientConfig.HUD_ENABLED.set(!ClientConfig.hudEnabled());
                ClientConfig.SPEC.save();
                b.setMessage(toggleLabel("spectrobesreforged.ui.hudVisible", ClientConfig.hudEnabled()));
            })
                .bounds(cx - 155, height - 52, 150, 20)
                .build()
        ).setMessage(toggleLabel("spectrobesreforged.ui.hudVisible", ClientConfig.hudEnabled()));
        addRenderableWidget(
            Button.builder(Component.translatable("spectrobesreforged.configuration.hudTeam"), b -> {
                ClientConfig.HUD_TEAM.set(!ClientConfig.hudTeam());
                ClientConfig.SPEC.save();
                b.setMessage(toggleLabel("spectrobesreforged.ui.hudTeamToggle", ClientConfig.hudTeam()));
            })
                .bounds(cx + 5, height - 52, 150, 20)
                .build()
        ).setMessage(toggleLabel("spectrobesreforged.ui.hudTeamToggle", ClientConfig.hudTeam()));
        addRenderableWidget(
            Button.builder(ModSettingsScreen.label("reset"), b -> {
                ClientConfig.HUD_X.set(0);
                ClientConfig.HUD_Y.set(100);
                ClientConfig.HUD_SCALE.set(100);
                ClientConfig.HUD_ENABLED.set(true);
                ClientConfig.HUD_TEAM.set(true);
                ClientConfig.SPEC.save();
                rebuildWidgets();
            })
                .bounds(cx - 155, height - 27, 150, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(ModSettingsScreen.label("done"), b -> onClose())
                .bounds(cx + 5, height - 27, 150, 20)
                .build()
        );
    }

    // The world remains visible as a reference; blur must never run after the preview.
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        if (minecraft.level == null) renderPanorama(g, partial);
        g.fill(0, 0, width, height, 0x55071018);
    }

    private boolean overPanel(double mx, double my) {
        return mx >= x() && mx <= x() + panelWidth() && my >= y() && my <= y() + panelHeight();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g, mx, my, partial);
        // Draw the widgets below without Screen.render applying its background a second time.
        boolean highlighted = dragging || overPanel(mx, my);
        int edge = highlighted ? 0xffa4f1ff : 0xff75cde8;
        int px = Math.round(x()),
            py = Math.round(y()),
            pw = Math.round(panelWidth()),
            ph = Math.round(panelHeight());
        if (dragging) {
            g.fill(px + pw / 2, 0, px + pw / 2 + 1, height, 0x4075cde8);
            g.fill(0, py + ph / 2, width, py + ph / 2 + 1, 0x4075cde8);
        }
        g.fill(px - 3, py - 3, px + pw + 3, py + ph + 3, 0x90000812);
        g.renderOutline(px - 2, py - 2, pw + 4, ph + 4, edge);
        for (int dx : new int[] { 0, pw - 4 })
            for (int dy : new int[] { 0, ph - 4 }) g.fill(px + dx, py + dy, px + dx + 4, py + dy + 4, edge);
        SpectrobeHudOverlay.drawPreview(g, minecraft, partial);
        // Keep controls opposite the preview; hide them while dragging to expose the whole screen.
        if (!dragging) {
            int nextOffset = y() + panelHeight() / 2 > height / 2f ? 128 - height : 0;
            if (nextOffset != toolbarOffset) {
                for (var widget : renderables)
                    if (widget instanceof net.minecraft.client.gui.components.AbstractWidget button) button.setY(
                        button.getY() + nextOffset - toolbarOffset
                    );
                toolbarOffset = nextOffset;
            }
            g.fill(0, height - 128 + toolbarOffset, width, height + toolbarOffset, 0xee0b1721);
            g.fill(0, height - 129 + toolbarOffset, width, height - 128 + toolbarOffset, 0xff386477);
            var help = font.split(ModSettingsScreen.label("drag"), Math.max(40, width - 16));
            for (int i = 0; i < Math.min(2, help.size()); i++) g.drawCenteredString(
                font,
                help.get(i),
                width / 2,
                height - 124 + toolbarOffset + i * 10,
                0xffe6eff5
            );
            for (var widget : renderables) widget.render(g, mx, my, partial);
            g.drawCenteredString(
                font,
                Component.translatable(
                    "spectrobesreforged.ui.hudStatus",
                    ClientConfig.HUD_SCALE.get(),
                    ClientConfig.hudX(),
                    ClientConfig.hudY()
                ),
                width / 2,
                height - 78 + toolbarOffset,
                0xffb7d6e5
            );
            g.drawCenteredString(
                font,
                ModSettingsScreen.label("hudKeyboard"),
                width / 2,
                height - 65 + toolbarOffset,
                0xff92b9cc
            );
        }
        if (highlighted && (dragging || my < height - 128 + toolbarOffset || my > height + toolbarOffset)) {
            var label = ModSettingsScreen.label(dragging ? "hudDragging" : "hudGrab");
            int labelX = Mth.clamp(px, 4, Math.max(4, width - font.width(label) - 12));
            int labelY = py >= 18 ? py - 17 : py + ph + 5;
            labelY = Mth.clamp(labelY, 2, Math.max(2, height - 144));
            g.fill(labelX - 3, labelY - 3, labelX + font.width(label) + 4, labelY + 12, 0xf0081721);
            g.drawString(font, label, labelX, labelY, 0xffa4f1ff, false);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0 && overPanel(mx, my)) {
            dragging = true;
            grabX = mx - x();
            grabY = my - y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging && button == 0) {
            ClientConfig.HUD_X.set(
                Mth.clamp((int) Math.round(((mx - grabX - SpectrobeHudOverlay.MARGIN) / Math.max(1, width - 2 * SpectrobeHudOverlay.MARGIN - panelWidth())) * 100), 0, 100)
            );
            ClientConfig.HUD_Y.set(
                Mth.clamp((int) Math.round(((my - grabY - SpectrobeHudOverlay.MARGIN) / Math.max(1, height - 2 * SpectrobeHudOverlay.MARGIN - panelHeight())) * 100), 0, 100)
            );
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging) {
            dragging = false;
            ClientConfig.SPEC.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        resizeHud((int) Math.signum(vertical));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int step = hasShiftDown() ? 5 : 1;
        int dx =
            key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? -step : key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT ? step : 0;
        int dy = key == org.lwjgl.glfw.GLFW.GLFW_KEY_UP ? -step : key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN ? step : 0;
        if (dx != 0 || dy != 0) {
            ClientConfig.HUD_X.set(Mth.clamp(ClientConfig.hudX() + dx, 0, 100));
            ClientConfig.HUD_Y.set(Mth.clamp(ClientConfig.hudY() + dy, 0, 100));
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private Component toggleLabel(String key, boolean enabled) {
        return Component.translatable(key)
            .append(": ")
            .append(Component.translatable(enabled ? "options.on" : "options.off"));
    }

    private Component cornerLabel() {
        return Component.translatable("spectrobesreforged.ui.hudCorner")
            .append(": ")
            .append(Component.translatable("spectrobesreforged.ui.hudCorner." + CORNER_KEYS[corner()]));
    }

    /**
     * One step bigger or smaller. The HUD is drawn at whole screen pixels per HUD pixel, so only a few sizes
     * really differ (at GUI scale 3: 67%, 100%, 133%...); each step jumps straight to the next one.
     */
    private void resizeHud(int direction) {
        if (direction == 0) return;
        double gui = minecraft.getWindow().getGuiScale();
        int current = Math.max(1, (int) Math.round(gui * ClientConfig.hudScale()));
        for (int pixels = current + direction; pixels >= 1; pixels += direction) {
            int percent = Mth.clamp((int) Math.round(pixels * 100 / gui), 50, 150);
            int reached = Math.max(1, Math.round((float) gui * (percent / 100f)));
            if (reached == pixels) {
                // Saved once when the screen closes, not on every scroll notch.
                ClientConfig.HUD_SCALE.set(percent);
                return;
            }
            if (percent == 50 || percent == 150) return;
        }
    }

    @Override
    public void removed() {
        dragging = false;
        ClientConfig.SPEC.save();
    }

    @Override
    public void onClose() {
        ClientConfig.SPEC.save();
        minecraft.setScreen(parent);
    }
}
