package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * Shakor, a Flash fish that swims through the air: its basic attack charges up and rushes forward spinning like a
 * drill, and the Gorabore ability aims its blade at the target, then lunges with a rotating attack.
 */
public final class ShakorMoveset implements Moveset {
    public float width() { return 1.15F; }
    public float height() { return 1.85F; }
    public double basicReach() { return 3.5; }
    public double abilityReach() { return 8; }
    public int basicTicks() { return 24; }
    public int abilityTicks() { return 40; }
    public String abilityAnimation() { return "gorabore"; }

    public void basic(Strike s, int frame) {
        // Charges up: sparks gather on its blade before the rush.
        if (frame < 8 && frame % 2 == 0) gather(s, frame / 8F);
        dash(s, frame - 8, 11, .26, 1F);
    }

    public void ability(Strike s, int frame) {
        // Takes aim: a line of sparks runs from its blade toward the target.
        if (frame < 13) {
            if (frame % 2 == 0) gather(s, frame / 13F);
            if (frame % 3 == 0) aim(s, frame / 12.0);
        }
        dash(s, frame - 13, 19, .41, 2.4F);
    }

    /** Sparks drawn in toward the tip of its blade; {@code progress} from 0 to 1 tightens and raises them. */
    private static void gather(Strike s, float progress) {
        var tip = blade(s);
        double r = 1.1 - progress * .7;
        for (int i = 0; i < 4; i++) {
            double a = s.mob.tickCount * .5 + i * Math.PI / 2;
            var p = tip.add(s.side().scale(Math.cos(a) * r)).add(0, Math.sin(a) * r, 0);
            s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** The aiming line, drawn out to the ability's reach as the wind-up advances. */
    private void aim(Strike s, double progress) {
        var tip = blade(s);
        int dots = (int) Math.ceil(abilityReach() * Math.min(1, progress));
        for (int i = 1; i <= dots; i++) {
            var p = tip.add(s.forward.scale(i));
            s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y - .3, p.z, 1, .03, .03, .03, 0);
        }
    }

    private static Vec3 blade(Strike s) {
        return s.mob.position().add(s.forward.scale(1.1)).add(0, 1, 0);
    }

    // One hit per target per pass, including enemies between the start and the aimed target.
    private void dash(Strike s, int step, int duration, double speed, float strength) {
        if (step < 0 || step >= duration) return;
        var mob = s.mob;
        boolean gorabore = strength > 1;
        if (step == 0) {
            s.sound(ModSounds.sfx("spectrobe.swing"), 1F, gorabore ? .8F : 1.2F);
            // The burst it leaves behind when it shoots off.
            var back = mob.position().add(0, 1, 0);
            s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y, back.z, gorabore ? 24 : 10, .4, .4, .4, .3);
            s.level.sendParticles(ParticleTypes.CLOUD, back.x, back.y - .6, back.z, gorabore ? 6 : 3, .3, .1, .3, .02);
        }
        var start = mob.getBoundingBox();
        var before = mob.position();
        var delta = s.forward.scale(speed);
        // Stop at walls and ledges, but keep striking whatever is already in reach.
        if (s.level.noCollision(mob, start.expandTowards(delta)) &&
            !s.level.noCollision(mob, start.move(delta).move(0,-1.1,0))) mob.move(MoverType.SELF, delta);
        var path = start.minmax(mob.getBoundingBox()).expandTowards(s.forward.scale(1.45)).inflate(.4,.1,.4);
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, path)) {
            if (k.isAlive() && k.position().subtract(before).dot(s.forward) >= -.5 &&
                mob.hasLineOfSight(k) && s.struck.add(k.getId()) && s.hit(k, s.power * strength, s.forward) && gorabore)
                // Gorabore's blade hits with a crack of lightning.
                s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, k.getX(), k.getY() + k.getBbHeight() * .6, k.getZ(), 16, .3, .4, .3, .25);
        }
        // A drill: two trails spiral around the line it travels along, with sparks at the blade.
        double angle = step * Math.PI * 2 * (gorabore ? 3 : 1) / duration;
        for (int arm = 0; arm < 2; arm++) {
            double a = angle + arm * Math.PI;
            var trail = mob.position().add(s.side().scale(Math.cos(a) * .8));
            s.level.sendParticles(ParticleTypes.END_ROD, trail.x, trail.y + 1 + Math.sin(a) * .8, trail.z, 2, .06, .06, .06, .01);
        }
        if (gorabore) {
            var tip = blade(s);
            s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z, 3, .15, .15, .15, .05);
        }
    }
}
