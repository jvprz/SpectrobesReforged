package com.jvprz.spectrobesreforged.client.screen;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/** Explicit community links: no automatic prompts or server chat announcements. */
public final class ModSettingsScreen extends Screen {

    private final ModContainer container;
    private final Screen parent;

    public ModSettingsScreen(ModContainer container, Screen parent) {
        super(label("settings"));
        this.container = container;
        this.parent = parent;
    }

    private void openClientPreferences() {
        net.neoforged.fml.config.ModConfigs.getConfigSet(net.neoforged.fml.config.ModConfig.Type.CLIENT)
            .stream()
            .filter(config -> config.getModId().equals(container.getModId()))
            .findFirst()
            .ifPresent(config ->
                minecraft.setScreen(
                    new ConfigurationScreen.ConfigurationSectionScreen(
                        this,
                        net.neoforged.fml.config.ModConfig.Type.CLIENT,
                        config,
                        label("preferences")
                    )
                )
            );
    }

    static Component label(String key) {
        return Component.translatable("spectrobesreforged.ui." + key);
    }

    private int contentWidth() {
        return Math.min(240, width - 32);
    }

    private int feedbackHeight() {
        return font.split(label("feedback"), contentWidth() - 16).size() * font.lineHeight;
    }

    private int contentTop() {
        return Math.max(30, (height - (150 + feedbackHeight())) / 2);
    }

    @Override
    protected void init() {
        int w = contentWidth(),
            x = (width - w) / 2,
            y = contentTop();
        addRenderableWidget(
            Button.builder(label("hud"), b -> minecraft.setScreen(new HudLayoutScreen(this)))
                .bounds(x, y, w, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(label("preferences"), b -> openClientPreferences())
                .bounds(x, y + 26, w, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(Component.translatable("spectrobesreforged.voice.title"), b ->
                minecraft.setScreen(new AwakeningSettingsScreen(this))
            )
                .bounds(x, y + 52, w, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(label("discord"), b ->
                minecraft.setScreen(
                    new ConfirmLinkScreen(
                        accepted -> {
                            if (accepted) Util.getPlatform().openUri("https://discord.gg/7QkScUWBe9");
                            minecraft.setScreen(this);
                        },
                        "https://discord.gg/7QkScUWBe9",
                        true
                    )
                )
            )
                .bounds(x, y + 98 + feedbackHeight(), w, 20)
                .build()
        );
        addRenderableWidget(
            Button.builder(label("done"), b -> onClose())
                .bounds(x, y + 130 + feedbackHeight(), w, 20)
                .build()
        );
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int y = contentTop();
        g.drawCenteredString(font, title, width / 2, y - 28, 0xffe6eff5);
        var lines = font.split(label("feedback"), contentWidth() - 16);
        for (int i = 0; i < lines.size(); i++) g.drawCenteredString(
            font,
            lines.get(i),
            width / 2,
            y + 88 + i * font.lineHeight,
            0xffa0a0a0
        );
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
