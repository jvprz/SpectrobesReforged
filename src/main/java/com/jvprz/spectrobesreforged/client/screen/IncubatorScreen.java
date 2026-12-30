package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.incubator.MicrophoneInput;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.incubator.menu.IncubatorMenu;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Translucent hologram in the colours of the incubator's own screen: fossil slot, a nine-cell
 * signal meter (three cells per colour), a progress bar and the start/stop button.
 */
public class IncubatorScreen extends AbstractContainerScreen<IncubatorMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
        SpectrobesReforged.MODID,
        "textures/gui/incubator_screen.png"
    );
    private static final int TEXT = 0xffd6fff5, SHADOW = 0xff062e36, PAUSED = 0xffd6a55e;
    /** Ticks the opening unfold takes. */
    private static final float OPEN_TICKS = 7;

    private HologramButton action;
    private MicrophoneInput microphone;
    private int microphoneTicks;
    private float displayed;
    private int previousSeconds = -1,
        successTicks;
    private boolean wasAwakening;
    private int resultColor;
    private int openTicks;

    public IncubatorScreen(IncubatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 221;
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
        action = addRenderableWidget(new HologramButton(leftPos + 50, topPos + 103));
        refresh();
    }

    private void press() {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(
            menu.containerId,
            menu.isAwakening()
                ? IncubatorMenu.STOP_BUTTON_ID
                : ClientConfig.microphoneAwakening()
                  ? IncubatorMenu.MICROPHONE_START_BUTTON_ID
                  : IncubatorMenu.START_BUTTON_ID
        );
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
        openTicks++;
        refresh();
        if (
            menu.canUseMicrophone() &&
            menu.isAwakening() &&
            menu.getSignalSource() == 4 &&
            menu.getAwakeningProgress() < 200
        ) {
            if (microphone == null) {
                microphone = new MicrophoneInput();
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
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.AWAKENING_COMPLETE.get(), 1F));
            }
        }
        previousSeconds = seconds;
        wasAwakening = menu.isAwakening();
    }

    /** Blits part of the sheet; callers turn blending on, since the sheet is translucent. */
    private void sprite(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
        g.blit(TEXTURE, leftPos + x, topPos + y, u, v, w, h, 256, 256);
    }

    private void label(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x + 1, y + 1, SHADOW, false);
        g.drawString(font, text, x, y, color, false);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        boolean complete = menu.isDelivering() || successTicks > 0;
        int selectedColor = complete && !menu.isDelivering() ? resultColor : menu.getSelectedColor();
        RenderSystem.enableBlend();
        // The panel carries a one-pixel halo, so it starts one pixel up and left.
        sprite(g, -1, -1, 0, 0, 178, 223);
        if (menu.isAwakening() || complete) sprite(g, 7 + 54 * Math.clamp(selectedColor, 0, 2), 68, 178, 0, 54, 2);
        float level = ClientConfig.reducedMotion()
            ? menu.getCapturedFrequency()
            : Mth.lerp(partial, displayed, menu.getCapturedFrequency());
        for (int i = 0, lit = litCells(Math.round(level)); i < lit; i++) sprite(g, 7 + i * 18, 71, i * 18, 224, 18, 18);
        int fill = (160 * Math.clamp(menu.getAwakeningProgress(), 0, 200)) / 200;
        if (fill > 0) {
            if (menu.isPowered()) sprite(g, 8, 93, 0, 243, fill, 3);
            else g.fill(leftPos + 8, topPos + 93, leftPos + 8 + fill, topPos + 96, PAUSED);
        }
        if (microphoneSelected()) sprite(g, 164, 5, 178, 52, 7, 10);
        else sprite(g, 163, 5, 186, 52, 9, 10);
        RenderSystem.disableBlend();
        label(g, title, leftPos + 8, topPos + 6, TEXT);
        label(g, playerInventoryTitle, leftPos + 8, topPos + 128, TEXT);
    }

    /**
     * Each colour band has three cells: signal 1-5 lights cells 1-3, 6-10 cells 4-6 and 11-16
     * cells 7-9, so the lit group always matches the colour the signal chooses.
     */
    static int litCells(int signal) {
        if (signal <= 0) return 0;
        if (signal <= 5) return (signal * 3 + 4) / 5;
        if (signal <= 10) return 3 + ((signal - 5) * 3 + 4) / 5;
        return 6 + (Math.min(signal, 16) - 10 + 1) / 2;
    }

    private boolean microphoneSelected() {
        return menu.isAwakening() ? menu.getSignalSource() == 4 : ClientConfig.microphoneAwakening();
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

    /** True while the opening unfold has the pose stack scaled. */
    private boolean unfolding;

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // The world blur and dimming stay full screen; only the hologram itself unfolds.
        // AbstractContainerScreen draws the dimming and then renderBg here, so the scale goes in between.
        float open = ClientConfig.reducedMotion() ? 1 : Math.min(1, (openTicks + partial) / OPEN_TICKS);
        unfolding = open < 1;
        if (unfolding) {
            renderTransparentBackground(g);
            float middle = topPos + imageHeight / 2F;
            g.pose().pushPose();
            g.pose().translate(0, middle, 0);
            float eased = 1 - (1 - open) * (1 - open) * (1 - open); // ease-out: fast start, gentle landing
            g.pose().scale(1, Math.max(eased, 0.02F), 1);
            g.pose().translate(0, -middle, 0);
            renderBg(g, partial, mouseX, mouseY);
        } else super.renderBackground(g, mouseX, mouseY, partial);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        if (unfolding) {
            g.pose().popPose();
            unfolding = false;
            return;
        }
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(161, 3, 14, 14, mouseX, mouseY)) {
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
        } else if (isHovering(7, 67, 162, 23, mouseX, mouseY)) {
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
        } else if (isHovering(7, 91, 162, 7, mouseX, mouseY)) {
            g.renderTooltip(font, List.of(status(), text("seconds", seconds())), Optional.empty(), mouseX, mouseY);
        }
    }

    /** Start/stop button drawn from the hologram sheet: normal, hover and disabled plates. */
    private final class HologramButton extends AbstractButton {

        HologramButton(int x, int y) {
            super(x, y, 76, 16, Component.empty());
        }

        @Override
        public void onPress() {
            press();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            int v = !active ? 36 : isHoveredOrFocused() ? 20 : 4;
            RenderSystem.enableBlend();
            g.blit(TEXTURE, getX(), getY(), 178, v, width, height, 256, 256);
            RenderSystem.disableBlend();
            Component message = getMessage();
            int x = getX() + (width - font.width(message)) / 2;
            g.drawString(font, message, x + 1, getY() + 5, SHADOW, false);
            g.drawString(font, message, x, getY() + 4, active ? TEXT : 0xff7fa8a4, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
