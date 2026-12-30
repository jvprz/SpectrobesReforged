package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Shared Prizmod screen texts and icons. */
public final class PrizmodUi {

    private PrizmodUi() {}

    public static Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.prizmod_ui." + key, args);
    }

    /** Display name, with medal marks when the player enabled them. */
    public static Component name(ClientPrizmodState.Entry entry) {
        boolean medals = ClientConfig.nameMedals();
        return SpectrobeNames.name(entry.species(), medals && entry.crowned(), medals && entry.cooperative());
    }

    /** Accent colour of an element (lower-case key), as the HUD uses it. */
    /** The one element palette of the Prizmod screens: its details and its species index. */
    public static int elementColor(String element) {
        return switch (element) {
            case "corona" -> 0xffe7a16e;
            case "aurora" -> 0xff83c9a5;
            case "flash" -> 0xff80bde8;
            default -> 0xff9bb3c6;
        };
    }

    public static void icon(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int size) {
        if (entry != null) g.blit(SpectrobeIcons.icon(entry.species(), entry.color()), x, y, 0, 0, size, size, size, size);
    }
}
