package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.battle.Battle;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * One move in progress: who is attacking, how hard, in which direction, and which Krawl it already hit. {@link Moves}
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

    /** A Spectrobe's hit: Defense already stands for the Krawl's toughness, so it skips armor. */
    private static final ResourceKey<DamageType> STRIKE_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "spectrobe_strike"));
    private DamageSource source;

    private DamageSource source() {
        if (source == null) source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(STRIKE_DAMAGE), mob);
        return source;
    }

    /** A point {@code forward} blocks ahead of it and {@code up} blocks above its feet (its mouth, its blade). */
    public Vec3 at(double forward, double up) {
        return mob.position().add(this.forward.scale(forward)).add(0, up, 0);
    }

    /** Moves it forward by {@code speed} blocks, unless a wall is in the way or the ground ends there. */
    public void step(double speed) {
        var box = mob.getBoundingBox();
        var delta = forward.scale(speed);
        if (level.noCollision(mob, box.expandTowards(delta)) && !level.noCollision(mob, box.move(delta).move(0, -1.1, 0)))
            mob.move(MoverType.SELF, delta);
    }

    /** Plays an attack sound at {@code at}; {@code step} feeds its volume and pitch steps. */
    public void sound(AttackDefinition.Sound sound, int step, Vec3 at) {
        sound(ModSounds.sfx(sound.sound()), at, sound.volume(step), sound.pitch(step));
    }

    /** Sends an attack's particles; {@code target} is the Krawl hit, for bursts placed on it. */
    public void burst(AttackDefinition.Burst burst, int frame, Entity target) {
        var particle = Particles.get(burst.particle(), this);
        if (particle == null) return;
        Vec3 base = switch (burst.at()) {
            case "target" -> target == null ? null : target.position().add(0, target.getBbHeight() * .6, 0);
            case "origin" -> origin;
            default -> mob.position();
        };
        if (base == null) return;
        var p = base.add(forward.scale(burst.forward())).add(0, burst.up(), 0);
        double scale = burst.shrink() > 0 ? Math.max(0, 1 - frame * burst.shrink()) : 1;
        var sp = burst.spread();
        level.sendParticles(particle, p.x, p.y, p.z, burst.count(), sp[0] * scale, sp[1] * scale, sp[2] * scale, burst.speed());
    }

    /**
     * Hurts a Krawl with feedback and pushes it along {@code direction}; returns whether it took the hit. The power
     * goes through battle math: the fighter's Attack against the Krawl's Defense, and the element match-up.
     */
    public boolean hit(KrawlEntity krawl, float power, Vec3 direction) {
        float damage = Battle.damage(power, attack, krawl.battleDefense(), element, krawl.element(), mob.getRandom());
        if (!krawl.isAlive()) return false;
        // Its owner's hit just before does not swallow this one; its own quick hits still respect the hurt cooldown.
        if (krawl.getLastHurtByMob() != mob) krawl.invulnerableTime = 0;
        if (!krawl.hurt(source(), damage)) return false;
        // A strong hit flashes, a weak one puffs, so the type match-up shows.
        float match = Battle.typeMultiplier(element, krawl.element());
        if (match > 1) level.sendParticles(ParticleTypes.ENCHANTED_HIT, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 14, .35, .35, .35, .3);
        else if (match < 1) level.sendParticles(ParticleTypes.SMOKE, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 8, .25, .25, .25, .02);
        krawl.knockback(.55, -direction.x, -direction.z);
        level.sendParticles(ParticleTypes.CRIT, krawl.getX(), krawl.getY() + krawl.getBbHeight() * .6, krawl.getZ(), 10, .3, .3, .3, .2);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, krawl.getX(), krawl.getY() + krawl.getBbHeight(), krawl.getZ(), 3, .2, .1, .2, .1);
        sound(ModSounds.sfx("spectrobe.hit"), krawl.position(), .9F, .9F + mob.getRandom().nextFloat() * .2F);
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
