package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.MoverType;

/**
 * Zozane, a Corona speed freak that bends like a spring: its basic attack lunges forward spinning, and the Turbinder
 * ability leaps into the air, spins at full speed and crashes into its foes, up to six times.
 */
public final class ZozaneMoveset implements Moveset {
    public float width() { return 1.3F; }
    public float height() { return 2.2F; }
    public double basicReach() { return 3.5; }
    public double abilityReach() { return 6; }
    public int basicTicks() { return 24; }
    public int abilityTicks() { return 42; }
    public String abilityAnimation() { return "turbinder"; }

    public void basic(Strike s, int frame) {
        if (frame == 4) leap(s, false);
        dash(s, frame - 6, 14, .23, 1F);
    }

    public void ability(Strike s, int frame) {
        if (frame == 8) leap(s, true);
        dash(s, frame - 10, 26, .23, 1.35F);
    }

    /** It springs off the ground: dust and bits of the block under its feet. */
    private static void leap(Strike s, boolean high) {
        var m = s.mob;
        s.level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .1, m.getZ(), high ? 10 : 5, .4, .05, .4, .03);
        var ground = s.level.getBlockState(BlockPos.containing(m.position()).below());
        if (!ground.isAir())
            s.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), m.getX(), m.getY() + .1, m.getZ(), high ? 16 : 8, .4, .05, .4, .15);
    }

    // Turbinder has six contact windows. Respect normal damage immunity between contacts.
    private void dash(Strike s, int step, int duration, double speed, float strength) {
        if (step < 0 || step >= duration) return;
        var mob = s.mob;
        boolean turbinder = strength > 1;
        if (turbinder && step % 5 == 0) {
            s.struck.clear();
            // Each contact window flares up, faster and higher pitched as the spin builds.
            if (step > 0) s.sound(ModSounds.sfx("spectrobe.swing"), .7F, .9F + step * .02F);
            var c = mob.position().add(0, 1, 0);
            s.level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 8, .5, .5, .5, .06);
        }
        if (step == 0) s.sound(ModSounds.sfx("spectrobe.swing"), 1F, turbinder ? .8F : 1.2F);
        var start = mob.getBoundingBox();
        var before = mob.position();
        var delta = s.forward.scale(speed);
        if (s.level.noCollision(mob, start.expandTowards(delta)) &&
            !s.level.noCollision(mob, start.move(delta).move(0,-1.1,0))) mob.move(MoverType.SELF, delta);
        var path = start.minmax(mob.getBoundingBox()).expandTowards(s.forward.scale(1.45)).inflate(.4,.1,.4);
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, path)) {
            if (k.isAlive() && k.position().subtract(before).dot(s.forward) >= -.5 &&
                mob.hasLineOfSight(k) && s.struck.add(k.getId()) && s.hit(k, s.power * strength, s.forward))
                s.level.sendParticles(ParticleTypes.FLAME, k.getX(), k.getY() + k.getBbHeight() * .6, k.getZ(), turbinder ? 12 : 6, .3, .4, .3, .08);
        }
        // It rolls forward like a wheel: a ring of fire turns in the plane it travels in.
        double angle = step * Math.PI * 2 * (turbinder ? 3 : 1) / duration;
        int spokes = turbinder ? 3 : 2;
        for (int i = 0; i < spokes; i++) {
            double a = -angle + i * Math.PI * 2 / spokes;
            var p = mob.position().add(s.forward.scale(Math.cos(a) * .9));
            s.level.sendParticles(ParticleTypes.FLAME, p.x, p.y + 1.1 + Math.sin(a) * .9, p.z, 2, .05, .05, .05, .01);
        }
        // Turbinder ends crashing back down.
        if (turbinder && step == duration - 1) {
            s.sound(ModSounds.sfx("spectrobe.smash"), 1F, 1.1F);
            s.level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + .3, mob.getZ(), 8, .5, .1, .5, .03);
            s.level.sendParticles(ParticleTypes.LAVA, mob.getX(), mob.getY() + .3, mob.getZ(), 5, .4, .1, .4, 0);
            leap(s, true);
        }
    }
}
