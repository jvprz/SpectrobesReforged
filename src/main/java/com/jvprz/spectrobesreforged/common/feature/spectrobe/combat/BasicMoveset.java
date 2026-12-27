package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;

/**
 * The fallback for an Adult that has no moves of its own yet: a lunging strike at the Krawl in front of it, and an
 * ability that is a heavier strike with a shock ring. Lets a new species fight as soon as it is playable.
 */
public final class BasicMoveset implements Moveset {

    private final float width, height;

    public BasicMoveset(float width, float height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public float width() {
        return width;
    }

    @Override
    public float height() {
        return height;
    }

    @Override
    public double basicReach() {
        return 2.2;
    }

    @Override
    public double abilityReach() {
        return 2.6;
    }

    @Override
    public int basicTicks() {
        return 16;
    }

    @Override
    public int abilityTicks() {
        return 24;
    }

    @Override
    public void basic(Strike s, int frame) {
        if (frame == 3) s.sound(ModSounds.sfx("spectrobe.swing"), .7F, 1.1F);
        if (frame == 8) strike(s, s.power, 1.2);
    }

    @Override
    public void ability(Strike s, int frame) {
        if (frame == 5) s.sound(ModSounds.sfx("spectrobe.swing"), 1F, .8F);
        if (frame != 12) return;
        var m = s.mob;
        s.sound(ModSounds.sfx("spectrobe.smash"), 1F, 1.1F);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            s.level.sendParticles(ParticleTypes.CRIT, m.getX() + Math.cos(a) * 2.5, m.getY() + .2, m.getZ() + Math.sin(a) * 2.5, 2, 0, .1, 0, .05);
        }
        strike(s, s.power * 1.8F, 2.5);
    }

    private static void strike(Strike s, float damage, double radius) {
        var m = s.mob;
        var front = m.position().add(s.forward.scale(radius * .6));
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(radius)))
            if (k.distanceToSqr(front) <= radius * radius && m.hasLineOfSight(k)) s.hit(k, damage, s.forward);
    }
}
