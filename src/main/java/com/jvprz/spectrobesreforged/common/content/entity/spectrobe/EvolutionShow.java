package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import java.util.UUID;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * The evolution scene: the Child rises and turns white with light, a flash turns it into its Adult form, the light
 * fades, and the Adult comes out to stay beside its owner. Purely visual: the Prizmod has already been updated.
 */
public final class EvolutionShow {

    /** Ticks until the flash that swaps the model, and until the scene ends. */
    public static final int FLASH = 30, END = 64;
    /** What a scene mob turns into, which Prizmod entry it is, and whose. Never saved: the scene is not either. */
    record Scene(String adult, UUID entry, UUID owner) {}

    private EvolutionShow() {}

    /** Starts the scene at {@code at} for this Child, which becomes {@code adult}. */
    public static void start(ServerPlayer owner, SpectrobeEntry child, String adult, Vec3 at) {
        var level = owner.serverLevel();
        var show = ModEntities.SPECTROBE.get().create(level);
        if (show == null) return;
        show.setSpeciesKey(child.species());
        show.setStage(SpectrobeStage.CHILD);
        show.setTextureVariant(child.color());
        show.setNoAi(true);
        show.setNoGravity(true);
        show.setInvulnerable(true);
        show.evolutionScene = new Scene(adult, child.id(), owner.getUUID());
        show.moveTo(at.x, at.y, at.z, owner.getYRot() + 180, 0);
        show.yBodyRot = show.yHeadRot = owner.getYRot() + 180;
        if (!level.addFreshEntity(show)) return;
        level.playSound(null, show.blockPosition(), ModSounds.sfx("spectrobe.evolve_glow"), SoundSource.NEUTRAL, 1F, 1F);
    }

    static boolean isShow(SpectrobeEntity mob) {
        return mob.evolutionScene != null;
    }

    /** One server tick of the scene; returns false once the scene is over and the mob was removed. */
    static void tick(SpectrobeEntity mob, ServerLevel level) {
        int t = mob.evolutionTicks() + 1;
        mob.getEntityData().set(SpectrobeEntity.EVOLVING, t);
        double height = mob.getBbHeight();
        // A gentle rise while the light gathers, then it settles back down.
        mob.setPos(mob.getX(), mob.getY() + (t < FLASH ? .015 : t < FLASH + 20 ? -.0225 : 0), mob.getZ());
        if (t < FLASH && t % 2 == 0) {
            for (int i = 0; i < 3; i++) {
                double angle = t * .35 + i * Math.PI * 2 / 3, radius = .9 - t * .02;
                level.sendParticles(ParticleTypes.END_ROD, mob.getX() + Math.cos(angle) * radius,
                    mob.getY() + height * (t / (double) FLASH), mob.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
            }
        }
        if (t == FLASH) {
            mob.setSpeciesKey(mob.evolutionScene.adult());
            mob.setStage(SpectrobeStage.ADULT);
            mob.refreshDimensions();
            level.sendParticles(ParticleTypes.FLASH, mob.getX(), mob.getY() + height * .5, mob.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + height * .5, mob.getZ(), 60, .5, .6, .5, .18);
            level.playSound(null, mob.blockPosition(), ModSounds.sfx("spectrobe.evolve_flash"), SoundSource.NEUTRAL, 1.2F, 1F);
        }
        if (t > FLASH && t % 4 == 0)
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + mob.getBbHeight() * .6, mob.getZ(), 2, .5, .5, .5, .02);
        if (t >= END) {
            var scene = mob.evolutionScene;
            if (level.getServer().getPlayerList().getPlayer(scene.owner()) instanceof ServerPlayer owner)
                TeamDeploy.sendOut(owner, scene.entry());
            mob.discard();
        }
    }

    /** How white and bright the Spectrobe glows: rises to full at the flash, then fades out. */
    public static float glow(int ticks, float partialTick) {
        if (ticks <= 0) return 0;
        float t = ticks + partialTick;
        if (t < FLASH) return t / FLASH;
        return Math.max(0, 1 - (t - FLASH) / (END - FLASH));
    }
}
