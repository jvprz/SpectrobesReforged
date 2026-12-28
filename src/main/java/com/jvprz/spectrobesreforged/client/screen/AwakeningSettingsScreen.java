package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.client.feature.incubator.MicrophoneInput;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AwakeningSettingsScreen extends Screen {

    private final Screen parent;
    private List<MicrophoneInput.Device> devices;
    private MicrophoneInput microphone;
    private boolean testing;
    private Button mode, device, test;
    private AbstractSliderButton sensitivity;

    public AwakeningSettingsScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("spectrobesreforged.voice." + key, args);
    }

    private static int gainAt(double value) {
        // Symmetric octaves: 25% -- 50% -- 100% -- 200% -- 400%.
        // A small center detent makes the default easy to select with mouse or keyboard.
        if (Math.abs(value - .5) < .012) return 100;
        return Math.clamp((int) Math.round(100 * Math.pow(4, 2 * value - 1)), 25, 400);
    }

    private static Component gainLabel(int gain) {
        return text(gain == 100 ? "gain_default" : "gain", gain);
    }

    private int contentWidth() {
        return Math.min(310, width - 24);
    }

    private int contentTop() {
        return Math.max(26, (height - 210) / 2);
    }

    @Override
    protected void init() {
        // Enumerated once per screen; a resize re-runs init().
        if (devices == null) devices = MicrophoneInput.devices();
        int w = contentWidth(),
            x = (width - w) / 2,
            y = contentTop(),
            column = (w - 10) / 2;
        mode = addRenderableWidget(
            Button.builder(Component.empty(), b -> {
                stop();
                ClientConfig.AWAKENING_INPUT.set(
                    ClientConfig.microphoneAwakening()
                        ? ClientConfig.AwakeningInput.GAME
                        : ClientConfig.AwakeningInput.MICROPHONE
                );
                ClientConfig.SPEC.save();
                refresh();
            })
                .bounds(x, y, column, 20)
                .build()
        );
        device = addRenderableWidget(
            Button.builder(Component.empty(), b -> {
                stop();
                int index = 0;
                for (int i = 0; i < devices.size(); i++) if (
                    devices.get(i).id().equals(ClientConfig.microphoneDevice())
                ) index = i;
                ClientConfig.MICROPHONE_DEVICE.set(devices.get((index + 1) % devices.size()).id());
                ClientConfig.SPEC.save();
                refresh();
            })
                .bounds(x + column + 10, y, w - column - 10, 20)
                .build()
        );
        sensitivity = addRenderableWidget(
            new AbstractSliderButton(
                x,
                y + 26,
                w,
                20,
                gainLabel(ClientConfig.MICROPHONE_GAIN.get()),
                Math.log(ClientConfig.MICROPHONE_GAIN.get() / 100.0) / Math.log(4) / 2 + .5
            ) {
                @Override
                protected void updateMessage() {
                    setMessage(gainLabel(gainAt(value)));
                }

                @Override
                protected void applyValue() {
                    ClientConfig.MICROPHONE_GAIN.set(gainAt(value));
                }
            }
        );
        test = addRenderableWidget(
            Button.builder(Component.empty(), b -> {
                if (testing) stop();
                else {
                    microphone = new MicrophoneInput();
                    microphone.start();
                    testing = true;
                }
                refresh();
            })
                .bounds(x, y + 52, w, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(ModSettingsScreen.label("done"), b -> onClose())
                .bounds(x, y + 188, w, 20)
                .build()
        );
        refresh();
    }

    private void refresh() {
        boolean enabled = ClientConfig.microphoneAwakening();
        var input = text("mode_label", ClientConfig.AWAKENING_INPUT.get().getTranslatedName());
        mode.setMessage(Component.literal(font.plainSubstrByWidth(input.getString(), mode.getWidth() - 8)));
        mode.setTooltip(Tooltip.create(input));
        String name = ClientConfig.microphoneDevice().isEmpty()
            ? text("default").getString()
            : text("unavailable").getString();
        for (var d : devices) if (!d.id().isEmpty() && d.id().equals(ClientConfig.microphoneDevice())) name = d.name();
        var fullDevice = text("device_label", name);
        device.setMessage(Component.literal(font.plainSubstrByWidth(fullDevice.getString(), device.getWidth() - 8)));
        device.setTooltip(Tooltip.create(fullDevice));
        device.active = enabled;
        sensitivity.active = enabled;
        test.active = enabled;
        test.setMessage(text(testing ? "stop_test" : "test"));
    }

    private void stop() {
        if (microphone != null) microphone.close();
        microphone = null;
        testing = false;
    }

    @Override
    public void removed() {
        stop();
        ClientConfig.SPEC.save();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int w = contentWidth(),
            x = (width - w) / 2,
            y = contentTop();
        boolean enabled = ClientConfig.microphoneAwakening();
        g.drawCenteredString(font, title, width / 2, y - 24, 0xffffffff);
        // Match Minecraft's dark inset meters and subdued option descriptions.
        g.fill(x, y + 81, x + w, y + 91, 0xff000000);
        int strength = microphone == null ? 0 : microphone.level();
        int[] colors = { 0xff6abfe8, 0xff9b9de9, 0xffdb93dc };
        for (int i = 0; i < 16; i++) {
            int from = x + 2 + ((w - 4) * i) / 16,
                to = x + 2 + ((w - 4) * (i + 1)) / 16 - 1;
            g.fill(from, y + 83, to, y + 89, enabled && i < strength ? colors[i < 5 ? 0 : i < 10 ? 1 : 2] : 0xff303030);
        }
        String state = !enabled
            ? "game_hint"
            : microphone != null && microphone.failed()
              ? "error"
              : testing
                ? "speak"
                : "test_hint";
        var lines = font.split(text(state), w);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawCenteredString(
            font,
            lines.get(i),
            width / 2,
            y + 99 + i * 10,
            microphone != null && microphone.failed() ? 0xffff7777 : 0xffa0a0a0
        );
        for (int band = 0; band < 3; band++) {
            int center = x + (w * (band * 2 + 1)) / 6;
            g.drawCenteredString(
                font,
                text("band_" + (band + 1)),
                center,
                y + 125,
                enabled ? colors[band] : 0xff606060
            );
            g.drawCenteredString(
                font,
                Component.literal(band == 0 ? "0–5" : band == 1 ? "6–10" : "11–16"),
                center,
                y + 137,
                0xff808080
            );
        }
        var privacy = font.split(text("local"), w - 12);
        for (int i = 0; i < Math.min(2, privacy.size()); i++) g.drawCenteredString(
            font,
            privacy.get(i),
            width / 2,
            y + 155 + i * 10,
            0xff808080
        );
    }
}
