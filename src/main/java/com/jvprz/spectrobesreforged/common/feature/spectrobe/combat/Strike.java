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
    /** Power of a full hit before battle math, including the worn part's bonus. */
    public final float power;
    /** The fighter's Attack stat and element, for battle math. */
    public final int attack;
    public final String element;
    /** Horizontal unit vector toward the target when the move started. */
    public final Vec3 forward;
    /** Where the move started; a moveset may move it (for waves that travel). */
    public Vec3 origin;
    public final Set<Integer> struck = new HashSet<>();

    public Strike(SpectrobeEntity mob, ServerLevel level, float power, int attack, String element, Vec3 forward) {
        this.mob = mob;
        this.level = level;
        this.power = power;
        this.attack = attack;
        this.element = element;
        this.forward = forward;
        this.origin = mob.position();
    }

    /** The side vector, perpendicular to {@link #forward} on the ground. */
    public Vec3 side() {
        return new Vec3(forward.z, 0, -forward.x);
    }

    /**
     * A Spectrobe's hit: Defense already stands for the Krawl's toughness, so it skips armor.
     */
    private net.minecraft.world.damagesource.DamageSource source() {
        var type = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("spectrobesreforged", "spectrobe_strike"));
        return new net.minecraft.world.damagesource.DamageSource(level.registryAccess()
            .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(type), mob);
    }

    /**
     * Hurts a Krawl with feedback and pushes it along {@code direction}; returns whether it took the hit. The power
     * goes through battle math: the fighter's Attack against the Krawl's Defense, and the element match-up.
     */
    public boolean hit(KrawlEntity krawl, float power, Vec3 direction) {
        float damage = com.jvprz.spectrobesreforged.common.feature.battle.Battle.damage(power, attack, krawl.battleDefense(), element, krawl.element(), mob.getRandom());
        if (!krawl.isAlive()) return false;
        // Its owner's hit just before does not swallow this one; its own quick hits still respect the hurt cooldown.
        if (krawl.getLastHurtByMob() != mob) krawl.invulnerableTime = 0;
        if (!krawl.hurt(source(), damage)) return false;
        // A strong hit flashes, a weak one puffs, so the type match-up shows.
        float match = com.jvprz.spectrobesreforged.common.feature.battle.Battle.typeMultiplier(element, krawl.element());
        if (match > 1) level.sendParticles(ParticleTypes.ENCHANTED_HIT, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 14, .35, .35, .35, .3);
        else if (match < 1) level.sendParticles(ParticleTypes.SMOKE, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 8, .25, .25, .25, .02);
        krawl.knockback(.55, -direction.x, -direction.z);
        level.sendParticles(ParticleTypes.CRIT, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 10, .3, .3, .3, .2);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, krawl.getX(), krawl.getY() + krawl.getBbHeight(), krawl.getZ(), 3, .2, .1, .2, .1);
        sound(com.jvprz.spectrobesreforged.common.registry.ModSounds.sfx("spectrobe.hit"), krawl.position(), .9F, .9F + mob.getRandom().nextFloat() * .2F);
        return true;
    }

    public void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.NEUTRAL, volume, pitch);
    }

    /** The Spectrobe shouts as it starts its ability: its own cry, pitched down. */
    public void cry(float pitch) {
        mob.effortCry(pitch);
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        sound(sound, mob.position(), volume, pitch);
    }
}
