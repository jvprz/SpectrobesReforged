package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.incubator.menu.IncubatorMenu;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** BTP-inspired signal bands and countdown, adapted to nearby Minecraft sounds. */
public class IncubatorScreen extends AbstractContainerScreen<IncubatorMenu> {

    private static final int[] COLORS = { 0xff6abfe8, 0xff9b9de9, 0xffdb93dc };
    private Button action;
    private com.jvprz.spectrobesreforged.client.feature.incubator.MicrophoneInput microphone;
    private int microphoneTicks;
    private float displayed;
    private int previousSeconds = -1,
        successTicks;
    private boolean wasAwakening;
    private int resultColor, resultFossilId;

    public IncubatorScreen(IncubatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 216;
        imageHeight = 248;
    }

    private Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.awakening." + key, args);
    }

    private int seconds() {
        return Math.max(0, (200 - menu.getAwakeningProgress() + 19) / 20);
    }

    private Component status() {
        if (menu.isDelivering() || successTicks > 0) return text("complete");
        if (!menu.isPowered()) return text(menu.isAwakening() ? "paused" : "no_power");
        if (menu.isAwakening() && menu.getAwakeningProgress() >= 200) return text("waiting");
        if (menu.isAwakening()) return text(menu.getCapturedFrequency() > 0 ? "keep_signal" : "silence");
        return text(menu.getSlot(0).hasItem() ? "ready" : "insert");
    }

    @Override
    protected void init() {
        super.init();
        shownAwakening = null;
        action = addRenderableWidget(
            DeviceUi.button(font, text("start"), leftPos + 64, topPos + 134, 88, 18, b -> {
                if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(
                    menu.containerId,
                    menu.isAwakening()
                        ? IncubatorMenu.STOP_BUTTON_ID
                        : ClientConfig.microphoneAwakening()
                          ? IncubatorMenu.MICROPHONE_START_BUTTON_ID
                          : IncubatorMenu.START_BUTTON_ID
                );
            })
        );
        refresh();
    }

    /** The button's current state; message and tooltip are only rebuilt when it flips. */
    private Boolean shownAwakening;

    private void refresh() {
        action.active = menu.canStart() || (menu.isAwakening() && menu.getAwakeningProgress() < 200);
        boolean awakening = menu.isAwakening();
        if (shownAwakening != null && shownAwakening == awakening) return;
        shownAwakening = awakening;
        action.setMessage(text(awakening ? "stop" : "start"));
        action.setTooltip(Tooltip.create(text(awakening ? "stop_hint" : "start_hint")));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
        if (
            menu.canUseMicrophone() &&
            menu.isAwakening() &&
            menu.getSignalSource() == 4 &&
            menu.getAwakeningProgress() < 200
        ) {
            if (microphone == null) {
                microphone = new com.jvprz.spectrobesreforged.client.feature.incubator.MicrophoneInput();
                microphone.start();
            }
            if (
                ++microphoneTicks % 4 == 0 && minecraft != null && minecraft.gameMode != null
            ) minecraft.gameMode.handleInventoryButtonClick(
                menu.containerId,
                IncubatorMenu.MICROPHONE_LEVEL_BASE + microphone.level()
            );
        } else stopMicrophone();
        displayed = ClientConfig.reducedMotion()
            ? menu.getCapturedFrequency()
            : displayed + (menu.getCapturedFrequency() - displayed) * 0.5F;
        if (successTicks > 0) successTicks--;
        int seconds = seconds();
        if (
            menu.isAwakening() &&
            menu.isPowered() &&
            seconds > 0 &&
            seconds <= 3 &&
            seconds != previousSeconds &&
            minecraft != null
        ) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.AWAKENING_CUE.get(), 1.2F));
        if (wasAwakening && menu.isDelivering()) {
            successTicks = 42;
            resultColor = menu.getSelectedColor();
            resultFossilId = menu.getDeliveredFossilId();
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.AWAKENING_COMPLETE.get(), 1F));
            }
        }
        previousSeconds = seconds;
        wasAwakening = menu.isAwakening();
    }

    private void panel(GuiGraphics g, int x, int y, int width, int height, int color) {
        g.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + height, color);
        g.renderOutline(leftPos + x, topPos + y, width, height, 0xff405b6b);
    }

    private void bracket(GuiGraphics g, int x, int y, int w, int h, int color) {
        int xx = leftPos + x,
            yy = topPos + y;
        for (int side = 0; side < 2; side++) for (int bottom = 0; bottom < 2; bottom++) {
            int px = xx + side * (w - 1),
                py = yy + bottom * (h - 1);
            g.fill(px - (side == 1 ? 6 : 0), py, px + (side == 0 ? 7 : 1), py + 1, color);
            g.fill(px, py - (bottom == 1 ? 6 : 0), px + 1, py + (bottom == 0 ? 7 : 1), color);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        boolean complete = menu.isDelivering() || successTicks > 0;
        int selectedColor = menu.isDelivering() || !complete ? menu.getSelectedColor() : resultColor;
        int color = COLORS[Math.clamp(selectedColor, 0, 2)];
        boolean running = menu.isAwakening() && menu.isPowered();
        float time = minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime() + partial;
        DeviceUi.frame(g, leftPos, topPos, imageWidth, imageHeight);
        panel(g, 8, 6, 200, 148, 0xff1b2b34);
        g.fill(leftPos + 9, topPos + 7, leftPos + 207, topPos + 31, 0xff2e434b);
        g.drawString(
            font,
            font.plainSubstrByWidth(title.getString(), 164),
            leftPos + 14,
            topPos + 15,
            DeviceUi.TEXT,
            false
        );
        drawInputIcon(g);

        var fossil = menu.getSlot(0).getItem();
        Component specimenName = fossil.isEmpty() ? text("fossil") : fossil.getHoverName();
        int id = menu.isDelivering() ? menu.getDeliveredFossilId() : resultFossilId;
        var item = net.minecraft.world.item.Item.byId(id);
        var path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
        String species = path.endsWith("_fossil") ? path.substring(0, path.length() - 7) : "";
        if (complete && !species.isEmpty()) specimenName =
            com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames.name(species, false);
        g.drawCenteredString(
            font,
            font.plainSubstrByWidth(specimenName.getString(), 184),
            leftPos + 108,
            topPos + 37,
            DeviceUi.TEXT
        );

        // Symmetrical chamber: the actual, clickable fossil slot is at its center.
        panel(g, 70, 49, 76, 42, 0xff14242c);
        bracket(g, 67, 47, 82, 46, running || complete ? color : DeviceUi.EDGE);
        g.fill(leftPos + 76, topPos + 86, leftPos + 140, topPos + 88, DeviceUi.EDGE);
        g.fill(leftPos + 98, topPos + 60, leftPos + 118, topPos + 80, 0xff0d1c24);
        if (running && !ClientConfig.reducedMotion()) {
            int scan = 51 + (int) (time % 32);
            g.fill(leftPos + 73, topPos + scan, leftPos + 143, topPos + scan + 1, 0x305bd7ee);
        }
        if (complete && !species.isEmpty()) {
            var icon = com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons.icon(species, selectedColor);
            if (com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons.exists(species, selectedColor)) g.blit(
                icon,
                leftPos + 96,
                topPos + 57,
                0,
                0,
                24,
                24,
                24,
                24
            );
        }
        g.drawString(font, text("seconds", seconds()), leftPos + 16, topPos + 64, 0xffbdd4df, false);
        g.drawString(font, text("variant", selectedColor + 1), leftPos + 154, topPos + 63, color, false);
        // Each number sits directly above its complete signal band (5 / 5 / 6 cells).
        for (int band = 0; band < 3; band++) {
            int center = band == 0 ? 47 : band == 1 ? 102 : 163;
            g.drawCenteredString(
                font,
                Component.literal("" + (band + 1)),
                leftPos + center,
                topPos + 94,
                band == selectedColor ? COLORS[band] : 0xff78919e
            );
        }

        panel(g, 14, 105, 188, 9, 0xff08141f);
        float level = ClientConfig.reducedMotion()
            ? menu.getCapturedFrequency()
            : Mth.lerp(partial, displayed, menu.getCapturedFrequency());
        for (int i = 0; i < 16; i++) {
            int band = i < 5 ? 0 : i < 10 ? 1 : 2,
                x = leftPos + 21 + i * 11;
            boolean lit = i < Math.round(level);
            g.fill(x, topPos + 107, x + 9, topPos + 112, lit ? COLORS[band] : 0xff263a4a);
            if (lit) g.fill(x, topPos + 107, x + 9, topPos + 108, 0xffddf5ff);
            if (i == 4 || i == 9) g.fill(x + 10, topPos + 106, x + 11, topPos + 113, 0xff658196);
        }
        int progress = Math.clamp(menu.getAwakeningProgress(), 0, 200);
        g.fill(leftPos + 14, topPos + 128, leftPos + 202, topPos + 130, 0xff263e4e);
        g.fill(
            leftPos + 14,
            topPos + 128,
            leftPos + 14 + (188 * progress) / 200,
            topPos + 130,
            menu.isPowered() ? color : 0xffd6a55e
        );
        String statusLine = font.plainSubstrByWidth(status().getString(), 184);
        g.drawString(
            font,
            statusLine,
            leftPos + 108 - font.width(statusLine) / 2,
            topPos + 117,
            menu.isPowered() ? 0xffc7dce6 : 0xffffc888,
            false
        );

        g.drawString(font, playerInventoryTitle, leftPos + 28, topPos + 155, 0xffa9c0cd, false);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            panel(g, 27 + col * 18, 165 + row * 18, 18, 18, 0xff4b6269);
            g.fill(
                leftPos + 28 + col * 18,
                topPos + 166 + row * 18,
                leftPos + 44 + col * 18,
                topPos + 167 + row * 18,
                0xff08121b
            );
        }
        for (int col = 0; col < 9; col++) panel(g, 27 + col * 18, 223, 18, 18, 0xff4b6269);
    }

    private boolean microphoneSelected() {
        return menu.isAwakening() ? menu.getSignalSource() == 4 : ClientConfig.microphoneAwakening();
    }

    private void drawInputIcon(GuiGraphics g) {
        int x = leftPos + 188,
            y = topPos + 11;
        boolean enabled = microphoneSelected();
        int color = microphone != null && microphone.failed() ? 0xffdf9878 : enabled ? DeviceUi.ACCENT : 0xff8b9da7;
        g.fill(x, y, x + 14, y + 16, 0xff20353e);
        // Pixel microphone capsule, cradle, stem and foot; slash means game sounds.
        g.fill(x + 5, y + 2, x + 9, y + 8, color);
        g.fill(x + 3, y + 6, x + 4, y + 10, color);
        g.fill(x + 10, y + 6, x + 11, y + 10, color);
        g.fill(x + 4, y + 10, x + 10, y + 11, color);
        g.fill(x + 6, y + 11, x + 8, y + 13, color);
        g.fill(x + 4, y + 13, x + 10, y + 14, color);
        if (!enabled) for (int i = 0; i < 11; i++) g.fill(x + 1 + i, y + 13 - i, x + 3 + i, y + 14 - i, 0xffd19b7b);
    }

    private void stopMicrophone() {
        if (microphone != null) microphone.close();
        microphone = null;
    }

    @Override
    public void removed() {
        stopMicrophone();
        super.removed();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(186, 9, 18, 20, mouseX, mouseY)) {
            var method = Component.translatable(
                "spectrobesreforged.voice.mode." + (microphoneSelected() ? "microphone" : "game")
            );
            var description = Component.translatable("spectrobesreforged.voice.mode_label", method);
            if (microphone != null && microphone.failed()) g.renderTooltip(
                font,
                List.of(description, Component.translatable("spectrobesreforged.voice.error")),
                Optional.empty(),
                mouseX,
                mouseY
            );
            else g.renderTooltip(font, description, mouseX, mouseY);
        } else if (isHovering(14, 94, 188, 20, mouseX, mouseY)) {
            g.renderTooltip(
                font,
                List.of(
                    text("signal", menu.getCapturedFrequency()),
                    text("bands"),
                    microphoneSelected()
                        ? Component.translatable("spectrobesreforged.voice.hint")
                        : text("capture_hint"),
                    text("final_hint")
                ),
                Optional.empty(),
                mouseX,
                mouseY
            );
        } else if (isHovering(14, 116, 188, 11, mouseX, mouseY)) g.renderTooltip(font, status(), mouseX, mouseY);
    }
}
