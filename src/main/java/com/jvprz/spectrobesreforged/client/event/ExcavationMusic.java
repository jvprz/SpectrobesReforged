package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.screen.ExcavationScreen;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class ExcavationMusic {
    private static Track track;

    private ExcavationMusic() {}

    private static boolean shouldPlay(Minecraft client) {
        return client.level != null && client.screen instanceof ExcavationScreen
                && ClientConfig.volume() > 0 && client.options.getSoundSourceVolume(SoundSource.MUSIC) > 0
                && client.options.getSoundSourceVolume(SoundSource.MASTER) > 0;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var sounds = client.getSoundManager();
        if (track != null && !sounds.isActive(track)) track = null;
        if (shouldPlay(client) && track == null) {
            track = new Track();
            sounds.play(track);
        }
    }

    @SubscribeEvent
    public static void select(SelectMusicEvent event) {
        if (track != null && Minecraft.getInstance().getSoundManager().isActive(track)) {
            event.setMusic(null);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (track != null) Minecraft.getInstance().getSoundManager().stop(track);
        track = null;
    }

    static final class Track extends AbstractTickableSoundInstance {
        Track() {
            super(ModSounds.EXCAVATION_MUSIC.get(), SoundSource.MUSIC, RandomSource.create());
            relative = true;
            looping = true;
            attenuation = Attenuation.NONE;
            volume = .015F;
        }

        @Override
        public float getVolume() {
            return super.getVolume() * ClientConfig.volume();
        }

        @Override
        public void tick() {
            boolean playing = shouldPlay(Minecraft.getInstance());
            volume = Mth.clamp(volume + (playing ? .012F : -.012F), 0F, .22F);
            if (!playing && volume == 0F) stop();
        }
    }
}
