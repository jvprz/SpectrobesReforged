package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * Komanoto, a heavy Corona lion-dog: its basic attack is a short pounce and a bite, and the Chawjaw ability stokes
 * fire in its mouth, then lunges at the target and shuts its burning jaws on everything in front of it.
 */
public final class KomanotoMoveset implements Moveset {
    public float width() { return 1.4F; }
    public float height() { return 2.0F; }
    public double basicReach() { return 2.8; }
    public double abilityReach() { return 6; }
    public int basicTicks() { return 18; }
    public int abilityTicks() { return 30; }
    public String abilityAnimation() { return "chawjaw"; }
    @Override
    public String chargeAnimation() { return "charge"; }

    /** How far in front of its mouth a bite reaches, in blocks. */
    static final double BITE = 1.6;

    public void basic(Strike s, int frame) {
        if (frame == 4) s.sound(ModSounds.sfx("spectrobe.swing"), .8F, 1.1F);
        // The pounce: it springs forward while its jaw opens, and bites as it closes.
        if (frame >= 5 && frame <= 9) lunge(s, .16);
        if (frame == 10) bite(s, 1F);
    }

    public void ability(Strike s, int frame) {
        if (frame == 1) {
            s.cry(.78F);
            s.sound(ModSounds.sfx("ability.chawjaw_stoke"), 1F, 1F);
        }
        // Stokes the fire: embers gather in its mouth while it crouches.
        if (frame < 14 && frame % 2 == 0) {
            var m = mouth(s);
            double r = .5 - frame * .025;
            s.level.sendParticles(ParticleTypes.FLAME, m.x, m.y, m.z, 3, r, r * .6, r, .01);
            if (frame % 4 == 0) s.level.sendParticles(ParticleTypes.SMOKE, m.x, m.y + .2, m.z, 2, .15, .1, .15, .01);
        }
        if (frame == 14) {
            s.sound(ModSounds.sfx("spectrobe.swing"), 1F, .7F);
            // The burst it leaves behind when it leaps.
            var back = s.mob.position();
            s.level.sendParticles(ParticleTypes.FLAME, back.x, back.y + .3, back.z, 14, .4, .1, .4, .05);
            s.level.sendParticles(ParticleTypes.POOF, back.x, back.y + .1, back.z, 5, .4, .05, .4, .02);
        }
        if (frame >= 15 && frame <= 21) {
            lunge(s, .45);
            // A trail of embers behind the fiery lunge.
            var m = mouth(s);
            s.level.sendParticles(ParticleTypes.FLAME, m.x, m.y, m.z, 4, .3, .25, .3, .02);
        }
        if (frame == 22) bite(s, 2.4F);
    }

    /** Its mouth, in front of its head. */
    private static Vec3 mouth(Strike s) {
        return s.mob.position().add(s.forward.scale(1.2)).add(0, 1, 0);
    }

    /** Moves it forward, stopping at walls, ledges and once a Krawl is already in its jaws' reach. */
    private static void lunge(Strike s, double speed) {
        var mob = s.mob;
        var box = mob.getBoundingBox();
        var delta = s.forward.scale(speed);
        if (!s.level.getEntitiesOfClass(KrawlEntity.class, box.expandTowards(s.forward.scale(.9)).inflate(.2, 0, .2), KrawlEntity::isAlive).isEmpty()) return;
        if (s.level.noCollision(mob, box.expandTowards(delta)) &&
            !s.level.noCollision(mob, box.move(delta).move(0, -1.1, 0))) mob.move(MoverType.SELF, delta);
    }

    /** The jaws shut: every Krawl right in front of it takes one hit. */
    private static void bite(Strike s, float strength) {
        var mob = s.mob;
        boolean chawjaw = strength > 1;
        if (chawjaw) s.sound(ModSounds.sfx("ability.chawjaw_bite"), 1F, 1F);
        else s.sound(ModSounds.sfx("spectrobe.swing"), 1F, 1.3F);
        var area = mob.getBoundingBox().expandTowards(s.forward.scale(BITE)).inflate(chawjaw ? .6 : .3, .1, chawjaw ? .6 : .3);
        for (var k : s.level.getEntitiesOfClass(KrawlEntity.class, area)) {
            if (k.isAlive() && k.position().subtract(mob.position()).dot(s.forward) >= -.3 &&
                mob.hasLineOfSight(k) && s.struck.add(k.getId()) && s.hit(k, s.power * strength, s.forward) && chawjaw)
                // Chawjaw's bite sets off a flare on whatever it catches.
                s.level.sendParticles(ParticleTypes.FLAME, k.getX(), k.getY() + k.getBbHeight() * .6, k.getZ(), 14, .3, .4, .3, .08);
        }
        var m = mouth(s);
        if (chawjaw) {
            s.level.sendParticles(ParticleTypes.FLAME, m.x, m.y, m.z, 20, .5, .35, .5, .12);
            s.level.sendParticles(ParticleTypes.LAVA, m.x, m.y, m.z, 4, .3, .2, .3, 0);
            s.level.sendParticles(ParticleTypes.LARGE_SMOKE, m.x, m.y + .2, m.z, 4, .3, .2, .3, .02);
        } else s.level.sendParticles(ParticleTypes.SMALL_FLAME, m.x, m.y, m.z, 6, .25, .15, .25, .03);
    }
}
