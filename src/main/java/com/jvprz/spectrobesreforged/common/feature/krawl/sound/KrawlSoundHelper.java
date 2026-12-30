package com.jvprz.spectrobesreforged.common.feature.krawl.sound;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.feature.krawl.data.KrawlDefinition;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;

public final class KrawlSoundHelper {

    private static final float DEFAULT_VOLUME = 0.35F;
    private static final float ATTACK_VOLUME = 0.45F;
    private static final float HURT_VOLUME = 0.45F;
    private static final float DEATH_VOLUME = 0.55F;

    private KrawlSoundHelper() {}

    /**
     * The usual voice of a species. Every Krawl shares the same sounds, so each species gets its own pitch: bigger
     * bodies sound deeper, and a fixed offset from the species key keeps look-alikes of the same size apart.
     */
    public static float speciesPitch(KrawlDefinition definition) {
        if (definition == null) return 1.0F;
        float size = definition.entity().width() * definition.entity().height();
        float bySize = 1.32F - 0.14F * size;
        // Stable per species: the same key always gives the same offset, from -0.12 to +0.12.
        float offset = (Math.floorMod(definition.key().hashCode(), 25) - 12) / 100F;
        return Math.max(0.7F, Math.min(1.4F, bySize + offset));
    }

    public static void playIdle(KrawlEntity krawl) {
        play(krawl, ModSounds.KRAWL_IDLE, DEFAULT_VOLUME, 0.04F);
    }

    public static void playAttack(KrawlEntity krawl) {
        play(krawl, ModSounds.KRAWL_ATTACK, ATTACK_VOLUME, 0.035F);
    }

    public static void playHurt(KrawlEntity krawl) {
        play(krawl, ModSounds.KRAWL_HURT, HURT_VOLUME, 0.04F);
    }

    public static void playDeath(KrawlEntity krawl) {
        play(krawl, ModSounds.KRAWL_DEATH, DEATH_VOLUME, 0.025F);
    }

    private static void play(KrawlEntity krawl, Supplier<SoundEvent> sound, float volume, float pitchVariation) {
        float pitch = krawl.getVoicePitch() * randomPitch(krawl, pitchVariation);
        krawl.playSound(sound.get(), volume, pitch);
    }

    private static float randomPitch(KrawlEntity krawl, float variation) {
        return 1.0F - variation + krawl.getRandom().nextFloat() * variation * 2.0F;
    }
}
