package com.jvprz.spectrobesreforged.client.ui;

import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/** Interface sounds of the HUD and the mod's screens, heard only by this player. */
public final class UiSounds {

    private UiSounds() {}

    /** Plays the mod sound effect {@code name} at normal pitch. */
    public static void play(String name, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.sfx(name), 1F, volume));
    }

    /** Plays a vanilla sound event as an interface sound. */
    public static void play(net.minecraft.sounds.SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    public static void play(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, float pitch, float volume) {
        play(sound.value(), pitch, volume);
    }
}
