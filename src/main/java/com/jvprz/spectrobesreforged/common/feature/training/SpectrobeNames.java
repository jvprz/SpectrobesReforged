package com.jvprz.spectrobesreforged.common.feature.training;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class SpectrobeNames {

    private SpectrobeNames() {}

    public static Component name(String species, boolean crown) {
        return name(species, crown, false);
    }

    public static Component name(String species, boolean crown, boolean cooperative) {
        String fallback = species.isEmpty() ? "?" : Character.toUpperCase(species.charAt(0)) + species.substring(1);
        var text = Component.empty().append(
            Component.translatableWithFallback("spectrobesreforged.spectrobe." + species, fallback)
        );
        if (crown) text.append(
            Component.literal(" ").append(com.jvprz.spectrobesreforged.common.feature.training.MedalSprites.perfect())
        );
        if (cooperative) text.append(
            Component.literal(" ").append(
                com.jvprz.spectrobesreforged.common.feature.training.MedalSprites.cooperative()
            )
        );
        return text;
    }
}
