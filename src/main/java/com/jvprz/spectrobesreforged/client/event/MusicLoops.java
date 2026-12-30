package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.team.ClientRaidKrawls;
import com.jvprz.spectrobesreforged.client.screen.ExcavationScreen;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * The mod's own music: tracks that loop while their situation lasts, fade in and out, and keep vanilla music quiet
 * meanwhile. Only one plays at a time; the first in {@link #LOOPS} whose situation holds wins.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class MusicLoops {

    /**
     * A looping track and when it plays. Volumes are per tick: {@code fadeIn} up to {@code max} while it should play,
     * {@code fadeOut} down to silence afterwards.
     */
    record Loop(Supplier<SoundEvent> sound, Predicate<Minecraft> when, float fadeIn, float fadeOut, float max) {}

    /** In priority order. */
    static final List<Loop> LOOPS = List.of(
        // The vortex raid's battle music, while this player takes part in a raid (the same signal that turns the
        // sky purple). About a second and a half in, two out: it outlasts the last Krawl a moment.
        new Loop(ModSounds.RAID_MUSIC::get, mc -> ClientRaidKrawls.state().players() > 0, .0125F, .008F, .35F),
        // The excavation table's music, while its screen is open.
        new Loop(ModSounds.EXCAVATION_MUSIC::get, mc -> mc.screen instanceof ExcavationScreen, .012F, .012F, .22F)
    );

    private static Track track;

    private MusicLoops() {}

    /** The loop that should be playing now, or null. */
    private static Loop wanted(Minecraft client) {
        if (
            client.level == null ||
            ClientConfig.volume() <= 0 ||
            client.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0 ||
            client.options.getSoundSourceVolume(SoundSource.MASTER) <= 0
        ) return null;
        for (var loop : LOOPS) if (loop.when().test(client)) return loop;
        return null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var sounds = client.getSoundManager();
        if (track != null && !sounds.isActive(track)) track = null;
        var wanted = wanted(client);
        // A different track fades out first; the wanted one starts once it is silent.
        if (wanted != null && track == null) {
            // Vanilla music stops so the two never overlap.
            client.getMusicManager().stopPlaying();
            track = new Track(wanted);
            sounds.play(track);
        }
    }

    @SubscribeEvent
    public static void select(SelectMusicEvent event) {
        if (track != null && Minecraft.getInstance().getSoundManager().isActive(track)) event.setMusic(null);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (track != null) Minecraft.getInstance().getSoundManager().stop(track);
        track = null;
    }

    /** One playing loop; it applies the mod's volume itself, so the sound preferences leave it alone. */
    static final class Track extends AbstractTickableSoundInstance {

        private final Loop loop;

        Track(Loop loop) {
            super(loop.sound().get(), SoundSource.MUSIC, RandomSource.create());
            this.loop = loop;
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
            boolean playing = wanted(Minecraft.getInstance()) == loop;
            volume = Mth.clamp(volume + (playing ? loop.fadeIn() : -loop.fadeOut()), 0F, loop.max());
            if (!playing && volume == 0F) stop();
        }
    }
}
