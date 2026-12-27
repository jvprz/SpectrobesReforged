package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * One move in progress: who is attacking, how hard, in which direction, and which Krawl it already hit. Movesets
 * use it to deal damage with the shared hit feedback (sparks, damage hearts, impact sound and knockback).
 */
public final class Strike {

    public final SpectrobeEntity mob;
    public final ServerLevel level;
    /** Damage of a full hit, from the fighter's attack stat and its worn part. */
    public final float power;
    /** Horizontal unit vector toward the target when the move started. */
    public final Vec3 forward;
    /** Where the move started; a moveset may move it (for waves that travel). */
    public Vec3 origin;
    public final Set<Integer> struck = new HashSet<>();

    public Strike(SpectrobeEntity mob, ServerLevel level, float power, Vec3 forward) {
        this.mob = mob;
        this.level = level;
        this.power = power;
        this.forward = forward;
        this.origin = mob.position();
    }

    /** The side vector, perpendicular to {@link #forward} on the ground. */
    public Vec3 side() {
        return new Vec3(forward.z, 0, -forward.x);
    }

    /** Hurts a Krawl with feedback and pushes it along {@code direction}; returns whether it took the hit. */
    public boolean hit(KrawlEntity krawl, float damage, Vec3 direction) {
        if (!krawl.isAlive() || !krawl.hurt(mob.damageSources().mobAttack(mob), damage)) return false;
        krawl.knockback(.55, -direction.x, -direction.z);
        level.sendParticles(ParticleTypes.CRIT, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 10, .3, .3, .3, .2);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, krawl.getX(), krawl.getY() + krawl.getBbHeight(), krawl.getZ(), 3, .2, .1, .2, .1);
        sound(com.jvprz.spectrobesreforged.common.registry.ModSounds.sfx("spectrobe.hit"), krawl.position(), .9F, .9F + mob.getRandom().nextFloat() * .2F);
        return true;
    }

    public void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.NEUTRAL, volume, pitch);
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        sound(sound, mob.position(), volume, pitch);
    }
}
