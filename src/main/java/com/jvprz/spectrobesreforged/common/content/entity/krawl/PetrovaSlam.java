package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class PetrovaSlam {
    private final Vec3 origin;
    private final Vec3 forward;
    private final Set<Integer> struck = new HashSet<>();

    PetrovaSlam(KrawlEntity mob) {
        origin = mob.position();
        forward = Vec3.directionFromRotation(0, mob.yBodyRot);
    }

    static boolean inside(double distance, double ahead, double height, int step) {
        return distance <= 1.6 + 0.6 * step && ahead >= distance * 0.5
            && height >= -0.75 && height <= 0.65;
    }

    void advance(KrawlEntity mob, int step) {
        ServerLevel level = (ServerLevel) mob.level();
        if (step == 0) {
            Vec3 impact = origin.add(forward.scale(1.6));
            level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.3F, 0.55F);
            level.sendParticles(ParticleTypes.POOF, impact.x, impact.y + 0.15, impact.z, 12, 0.45, 0.08, 0.45, 0.04);
        }

        double radius = 1.6 + step * 0.6;
        for (int i = -8; i <= 8; i++) {
            Vec3 point = origin.add(forward.yRot((float) (i * Math.PI / 24)).scale(radius));
            level.sendParticles(ParticleTypes.CLOUD, point.x, point.y + 0.12, point.z, 1, 0.045, 0.04, 0.045, 0.012);
        }

        AABB area = new AABB(origin, origin).inflate(radius, 1, radius);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (victim instanceof KrawlEntity || struck.contains(victim.getId()) || !mob.canAttack(victim)
                || mob.isAlliedTo(victim) || !victim.onGround()) continue;
            Vec3 delta = victim.position().subtract(origin);
            if (!inside(delta.horizontalDistance(), delta.dot(forward), delta.y, step) || !mob.hasLineOfSight(victim)) continue;
            struck.add(victim.getId());
            float damage = mob.attackDamage();
            if (victim.hurt(mob.damageSources().mobAttack(mob), step == 0 ? damage : damage * 0.5F)) {
                victim.knockback(0.48, -delta.x, -delta.z);
            }
        }
    }
}
