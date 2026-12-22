package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** The cry of detailed-rig companions: its sound, the triggered {@code cry} clip and a shared cooldown. */
final class CompanionVoice {

    private static final int COOLDOWN_TICKS = 80;

    private final SpectrobeEntity mob;
    private int nextCry;

    CompanionVoice(SpectrobeEntity mob) {
        this.mob = mob;
    }

    /** {@code entity.<cry>.cry} from the companion profile, falling back to Komainu's cry. */
    SoundEvent sound() {
        var sound = BuiltInRegistries.SOUND_EVENT.get(
            ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "entity." + mob.companionProfile().cry() + ".cry")
        );
        return sound != null ? sound : ModSounds.KOMAINU_CRY.get();
    }

    void cry(float pitch, float volume) {
        if (!mob.hasDetailedCompanionRig() || mob.level().isClientSide || mob.isSilent() || mob.tickCount < nextCry) return;
        nextCry = mob.tickCount + COOLDOWN_TICKS;
        if (!mob.hasCarriedMineral() && mob.getReaction() != 2) mob.triggerAnim("voice", "cry");
        mob.level().playSound(
            null,
            mob.getX(),
            mob.getY(),
            mob.getZ(),
            sound(),
            SoundSource.NEUTRAL,
            volume,
            pitch + (mob.getRandom().nextFloat() - .5F) * .10F
        );
    }

    /** The ambient sound for detailed rigs: silent while cooling down, scanning or reacting. */
    SoundEvent ambientSound() {
        return mob.tickCount < nextCry || mob.isRangePaused() || mob.getReaction() != 0 ? null : sound();
    }
}
