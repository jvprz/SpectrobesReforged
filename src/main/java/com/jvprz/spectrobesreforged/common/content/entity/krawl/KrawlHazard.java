package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Moldova's spore cloud: drifts a few blocks forward and stings each target it touches once. */
public final class KrawlHazard extends Projectile {
    private final Set<Integer> victims = new HashSet<>();
    private float damage;

    public KrawlHazard(EntityType<? extends KrawlHazard> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    static void release(KrawlEntity mob) {
        Vec3 front = Vec3.directionFromRotation(0, mob.yBodyRot);
        var hazard = new KrawlHazard(ModEntities.SPORES.get(), mob.level());
        hazard.setOwner(mob);
        hazard.damage = mob.attackDamage();
        Vec3 start = mob.position().add(0, 1.24, 0);
        Vec3 end = start.add(front.scale(0.45));
        if (!hazard.clear(start, end)) return;
        hazard.setDeltaMovement(front.scale(0.095));
        hazard.setPos(end);
        mob.level().addFreshEntity(hazard);
    }

    private boolean clear(Vec3 start, Vec3 end) {
        return level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
            .getType() == HitResult.Type.MISS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 next = position().add(getDeltaMovement());
        if (tickCount > 40 || !clear(position(), next)) {
            discard();
            return;
        }
        setPos(next);
        double spread = Math.min(1, (41-tickCount)/10.0);
        for (int i = 0; i < 10; i++) {
            server.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFFEACD32),
                getX()+random.nextGaussian()*0.32*spread, getY()+random.nextGaussian()*0.25*spread,
                getZ()+random.nextGaussian()*0.32*spread, 1, 0, 0, 0, 0);
        }
        double radius = 0.84;
        Vec3 center = position();
        for (var target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius))) {
            if (target instanceof KrawlEntity || target.isSpectator() || victims.contains(target.getId())
                || target.getBoundingBox().distanceToSqr(center) > radius*radius
                || !clear(center, target.getBoundingBox().getCenter())) continue;
            if (getOwner() instanceof LivingEntity owner && (owner.isAlliedTo(target) || !owner.canAttack(target))) continue;
            victims.add(target.getId());
            target.hurt(damageSources().thrown(this, getOwner()), damage);
        }
    }
}
