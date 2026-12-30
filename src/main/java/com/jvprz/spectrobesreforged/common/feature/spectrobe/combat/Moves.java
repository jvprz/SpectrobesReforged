package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.AttackDefinition.Burst;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;

/**
 * Plays one tick of an {@link AttackDefinition}. What every attack shares (its cry, timed sounds and particles, the
 * wind-up) runs here first; then its kind of movement: a dash, a bite, a sweep, a strike or travelling waves.
 */
public final class Moves {

    private Moves() {}

    /** One tick of {@code attack}; {@code frame} counts from 1. */
    public static void tick(Strike s, AttackDefinition attack, int frame) {
        if (attack.cry() != null && frame == attack.cry().tick()) s.cry(attack.cry().pitch());
        for (var sound : attack.sounds()) if (sound.tick() == frame) s.sound(sound, 0, s.mob.position());
        if (attack.windup() != null) windup(s, attack, frame);
        float power = s.power * attack.power();
        switch (attack.move()) {
            case "dash" -> dash(s, attack, attack.dash(), frame - attack.dash().from(), power);
            case "bite" -> bite(s, attack, attack.bite(), frame, power);
            case "sweep" -> sweep(s, attack.sweep(), frame, power);
            case "strike" -> strike(s, attack.strike(), frame, power);
            default -> wave(s, attack.wave(), frame, power);
        }
        for (var burst : attack.bursts()) if (burst.on(frame)) s.burst(burst, frame, null);
    }

    /** Sparks spinning in toward a point, tightening as it builds up, and a line drawn out toward its reach. */
    private static void windup(Strike s, AttackDefinition attack, int frame) {
        var w = attack.windup();
        if (frame >= w.until()) return;
        var particle = Particles.get(w.particle(), s);
        if (particle == null) return;
        var tip = s.at(w.forward(), w.up());
        if (frame % w.every() == 0) {
            double r = 1.1 - frame / (double) w.until() * .7;
            for (int i = 0; i < 4; i++) {
                double a = s.mob.tickCount * .5 + i * Math.PI / 2;
                var p = tip.add(s.side().scale(Math.cos(a) * r)).add(0, Math.sin(a) * r, 0);
                s.level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
        if (w.aimEvery() > 0 && frame % w.aimEvery() == 0) {
            int dots = (int) Math.ceil(attack.reach() * Math.min(1, frame / (w.until() - 1.0)));
            for (int i = 1; i <= dots; i++) {
                var p = tip.add(s.forward.scale(i));
                s.level.sendParticles(particle, p.x, p.y - .3, p.z, 1, .03, .03, .03, 0);
            }
        }
    }

    /** One tick of a rush: one hit per Krawl in its path, or one per window for a spin. */
    private static void dash(Strike s, AttackDefinition attack, AttackDefinition.Dash d, int step, float power) {
        if (step < 0 || step >= d.steps()) return;
        if (d.window() > 0 && step % d.window() == 0) {
            s.struck.clear();
            if (d.windowSound() != null) s.sound(d.windowSound(), step, s.mob.position());
            bursts(s, d.windowBursts(), step);
        }
        if (step == 0) {
            if (d.sound() != null) s.sound(d.sound(), 0, s.mob.position());
            bursts(s, d.release(), step);
        }
        var mob = s.mob;
        var start = mob.getBoundingBox();
        var before = mob.position();
        // Stop at walls and ledges, but keep striking whatever is already in reach.
        s.step(d.speed());
        var path = start.minmax(mob.getBoundingBox()).expandTowards(s.forward.scale(1.45)).inflate(.4, .1, .4);
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, path))
            if (k.isAlive() && k.position().subtract(before).dot(s.forward) >= -.5 && mob.hasLineOfSight(k) &&
                s.struck.add(k.getId()) && s.hit(k, power, s.forward))
                hitBursts(s, attack, k);
        bursts(s, d.trail(), step);
        if (step == d.steps() - 1) {
            if (d.endSound() != null) s.sound(d.endSound(), step, s.mob.position());
            bursts(s, d.end(), step);
        }
    }

    /** A lunge that stops once a Krawl is in its jaws' reach, then the jaws shut on everything right in front. */
    private static void bite(Strike s, AttackDefinition attack, AttackDefinition.Bite b, int frame, float power) {
        var mob = s.mob;
        if (frame >= b.from() && frame <= b.to() && b.from() > 0) {
            var box = mob.getBoundingBox();
            boolean close = !s.level.getEntitiesOfClass(KrawlEntity.class,
                box.expandTowards(s.forward.scale(.9)).inflate(.2, 0, .2), KrawlEntity::isAlive).isEmpty();
            if (!close) s.step(b.speed());
            bursts(s, b.trail(), frame);
        }
        if (frame != b.tick()) return;
        if (b.sound() != null) s.sound(b.sound(), 0, mob.position());
        var area = mob.getBoundingBox().expandTowards(s.forward.scale(b.range())).inflate(b.width(), .1, b.width());
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, area))
            if (k.isAlive() && k.position().subtract(mob.position()).dot(s.forward) >= -.3 && mob.hasLineOfSight(k) &&
                s.struck.add(k.getId()) && s.hit(k, power, s.forward))
                hitBursts(s, attack, k);
        bursts(s, b.bursts(), frame);
    }

    /** A hit all around it: every Krawl within the radius, pushed away from it. */
    private static void sweep(Strike s, AttackDefinition.Area a, int frame, float power) {
        if (frame != a.tick()) return;
        var m = s.mob;
        double r2 = a.radius() * a.radius();
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(a.radius()))) {
            var offset = k.position().subtract(m.position());
            if (offset.lengthSqr() <= r2 && m.hasLineOfSight(k)) s.hit(k, power, offset);
        }
        if (a.ring()) ring(s, a.radius());
    }

    /** A hit in front of it: every Krawl within the radius of a point ahead of it. */
    private static void strike(Strike s, AttackDefinition.Area a, int frame, float power) {
        if (frame != a.tick()) return;
        var m = s.mob;
        if (a.ring()) ring(s, a.radius());
        var front = m.position().add(s.forward.scale(a.radius() * .6));
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(a.radius())))
            if (k.distanceToSqr(front) <= a.radius() * a.radius() && m.hasLineOfSight(k)) s.hit(k, power, s.forward);
    }

    /** A shock ring on the ground at this radius. */
    private static void ring(Strike s, double radius) {
        var m = s.mob;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            s.level.sendParticles(ParticleTypes.CRIT, m.getX() + Math.cos(a) * radius, m.getY() + .2, m.getZ() + Math.sin(a) * radius, 2, 0, .1, 0, .05);
        }
    }

    /** Shock waves that travel along the ground from where the first one started, each hitting a Krawl once. */
    private static void wave(Strike s, AttackDefinition.Wave w, int frame, float power) {
        int step = w.step(frame);
        if (step < 0) return;
        int index = w.index(frame);
        var m = s.mob;
        if (frame == w.from()) s.origin = m.position();
        if (step == 0) {
            s.struck.clear();
            // Each wave starts with a ground smash.
            if (w.sound() != null) s.sound(w.sound(), index, s.origin);
            s.level.sendParticles(ParticleTypes.EXPLOSION, s.origin.x + s.forward.x, s.origin.y + .2, s.origin.z + s.forward.z, 1, 0, 0, 0, 0);
        }
        var center = s.origin.add(s.forward.scale(step + 1));
        var side = s.side();
        var ground = s.level.getBlockState(net.minecraft.core.BlockPos.containing(center).below());
        if (!ground.isAir()) {
            var dust = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground);
            for (int i = -4; i <= 4; i += 2) {
                var v = center.add(side.scale(i * .4));
                s.level.sendParticles(dust, v.x, v.y + .1, v.z, 3, .15, .05, .15, .1);
            }
        }
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, new AABB(center, center).inflate(w.width() + .4))) {
            var diff = k.position().subtract(center);
            if (Math.abs(diff.dot(s.forward)) <= w.depth() && Math.abs(diff.dot(side)) <= w.width() && Math.abs(diff.y) < w.height() &&
                m.hasLineOfSight(k) && s.struck.add(k.getId()))
                s.hit(k, power, s.forward);
        }
    }

    private static void bursts(Strike s, List<Burst> bursts, int frame) {
        for (var burst : bursts) s.burst(burst, frame, null);
    }

    private static void hitBursts(Strike s, AttackDefinition attack, KrawlEntity target) {
        for (var burst : attack.onHit()) s.burst(burst, 0, target);
    }
}
