package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;

/**
 * Spikan: a spinning sweep of its anchor tail all around it, and the Hammerlash ability, three shock waves that
 * travel nine blocks along the ground toward its target.
 */
public final class SpikanMoveset implements Moveset {

    /** Sweep reach, in blocks from Spikan's feet. */
    static final double SWEEP_RADIUS = 3;

    @Override
    public float width() {
        return 1.1F;
    }

    @Override
    public float height() {
        return 2.2F;
    }

    @Override
    public String abilityAnimation() {
        return "hammerlash";
    }

    @Override
    public double basicReach() {
        return 2.45;
    }

    @Override
    public double abilityReach() {
        return 7;
    }

    @Override
    public int basicTicks() {
        return 20;
    }

    @Override
    public int abilityTicks() {
        return 53;
    }

    @Override
    public int abilityAnimationEnd() {
        return 36;
    }

    static boolean inSweep(net.minecraft.world.phys.Vec3 offset) {
        return offset.lengthSqr() <= SWEEP_RADIUS * SWEEP_RADIUS;
    }

    /** Which step (0-8) of a wave travels on this tick of the Hammerlash, or -1: three waves from tick 20. */
    static int waveStep(int tick) {
        if (tick < 20 || tick > 52) return -1;
        int step = (tick - 20) % 12;
        return step < 9 ? step : -1;
    }

    @Override
    public void basic(Strike s, int frame) {
        if (frame == 4) s.sound(ModSounds.sfx("spectrobe.swing"), .8F, .9F);
        if (frame != 10) return;
        var m = s.mob;
        // A ring of slashes all around it.
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            s.level.sendParticles(ParticleTypes.SWEEP_ATTACK, m.getX() + Math.cos(a) * 2, m.getY() + .8, m.getZ() + Math.sin(a) * 2, 1, 0, 0, 0, 0);
        }
        s.sound(ModSounds.sfx("spectrobe.sweep"), 1F, 1F);
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(SWEEP_RADIUS)))
            if (inSweep(k.position().subtract(m.position())) && m.hasLineOfSight(k)) s.hit(k, s.power, k.position().subtract(m.position()));
    }

    @Override
    public void ability(Strike s, int frame) {
        var m = s.mob;
        if (frame == 14) s.sound(ModSounds.sfx("spectrobe.swing"), 1F, .7F);
        int step = waveStep(frame);
        if (step < 0) return;
        if (frame == 20) s.origin = m.position();
        if (step == 0) {
            s.struck.clear();
            // Each wave starts with a ground smash.
            s.sound(ModSounds.sfx("spectrobe.smash"), s.origin, 1F, .9F + frame * .004F);
            s.level.sendParticles(ParticleTypes.EXPLOSION, s.origin.x + s.forward.x, s.origin.y + .2, s.origin.z + s.forward.z, 1, 0, 0, 0, 0);
        }
        var center = s.origin.add(s.forward.scale(step + 1));
        var side = s.side();
        var ground = s.level.getBlockState(BlockPos.containing(center).below());
        for (int i = -5; i <= 5; i++) {
            var v = center.add(side.scale(i * .4));
            s.level.sendParticles(ParticleTypes.CRIT, v.x, v.y + .2, v.z, 3, .1, .15, .1, .08);
            if (!ground.isAir() && i % 2 == 0)
                s.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), v.x, v.y + .1, v.z, 3, .15, .05, .15, .1);
        }
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, new AABB(center, center).inflate(2.5))) {
            var diff = k.position().subtract(center);
            if (Math.abs(diff.dot(s.forward)) <= .65 && Math.abs(diff.dot(side)) <= 2.1 && Math.abs(diff.y) < 1.6 &&
                m.hasLineOfSight(k) && s.struck.add(k.getId()))
                s.hit(k, s.power * .8F, s.forward);
        }
    }
}
