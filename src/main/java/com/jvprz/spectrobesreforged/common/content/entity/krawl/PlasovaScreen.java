package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlasovaScreen extends ThrowableProjectile {
    public PlasovaScreen(EntityType<? extends PlasovaScreen> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    static void fire(KrawlEntity owner, LivingEntity target, int side) {
        var shot = new PlasovaScreen(ModEntities.PLASOVA_SCREEN.get(), owner.level());
        shot.setOwner(owner);
        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 lateral = aim.subtract(owner.position()).cross(new Vec3(0, 1, 0)).normalize().scale(side * 0.36);
        shot.setPos(owner.position().add(0, 1.08, 0).add(lateral));
        Vec3 delta = aim.subtract(shot.position());
        shot.shoot(delta.x, delta.y, delta.z, 0.85F, 0);
        owner.level().addFreshEntity(shot);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        // Never hits other Krawl: in a vortex the whole group fights together.
        return !(entity instanceof KrawlEntity) && !(entity instanceof PlasovaScreen) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!level().isClientSide && getOwner() instanceof KrawlEntity owner) {
            hit.getEntity().hurt(damageSources().thrown(this, owner), owner.attackDamage());
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= 30) discard();
    }
}
