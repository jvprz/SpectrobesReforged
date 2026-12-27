package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Swarmec's bomb. It is lobbed in an arc to where the target stands, lands, fizzes for {@link #FUSE_TICKS} while it
 * blinks faster and shows its blast ring, then explodes: full damage at the centre, less towards the edge, no
 * block damage and never hurts other Krawl. Players get time to step out of the ring.
 */
public final class SludgeBomb extends ThrowableProjectile {

    public static final int FUSE_TICKS = 36;
    public static final double RADIUS = 3.0;
    /** Damage left at the edge of the blast, as a share of the centre damage. */
    public static final float EDGE_DAMAGE = 0.4F;
    private static final double GRAVITY = 0.03;
    private static final int MAX_FLIGHT_TICKS = 80;

    /** -1 while flying; afterwards the ticks left before it explodes. Synced so the client can blink. */
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(SludgeBomb.class, EntityDataSerializers.INT);
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(1F, 0.45F, 0.1F), 0.9F);
    private static final DustParticleOptions SLUDGE = new DustParticleOptions(new Vector3f(0.3F, 0.08F, 0.4F), 1.6F);

    private float damage = 4;

    public SludgeBomb(EntityType<? extends SludgeBomb> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FUSE, -1);
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    public int fuse() {
        return entityData.get(FUSE);
    }

    public boolean armed() {
        return fuse() >= 0;
    }

    /** Throws a bomb from the Krawl so it lands at the target's feet. Returns the bomb, or null if blocked. */
    public static SludgeBomb lob(KrawlEntity owner, LivingEntity target) {
        var bomb = new SludgeBomb(ModEntities.SLUDGE_BOMB.get(), owner.level());
        bomb.setOwner(owner);
        bomb.damage = owner.attackDamage();
        Vec3 front = Vec3.directionFromRotation(0, owner.yBodyRot);
        Vec3 start = owner.position().add(0, owner.getBbHeight() * 0.75, 0).add(front.scale(owner.getBbWidth() * 0.4));
        // Do not spawn the bomb inside a wall in front of the Krawl.
        var eye = owner.getEyePosition();
        if (owner.level().clip(new ClipContext(eye, start, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() != HitResult.Type.MISS)
            start = eye;
        bomb.setPos(start);
        bomb.setDeltaMovement(launchVelocity(start, target.position()));
        owner.level().addFreshEntity(bomb);
        owner.level().playSound(null, start.x, start.y, start.z, SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.8F, 0.6F);
        return bomb;
    }

    /**
     * Velocity that carries a projectile from {@code from} to {@code to} under this bomb's gravity and the 0.99 air
     * drag of throwable projectiles. Farther targets get a longer, higher arc.
     */
    static Vec3 launchVelocity(Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        double horizontal = delta.horizontalDistance();
        int ticks = Mth.clamp((int) Math.round(horizontal * 2.2), 12, 30);
        // Average speed kept per tick under drag, so the bomb does not fall short.
        double keep = (1 - Math.pow(0.99, ticks)) / (0.01 * ticks);
        double vy = (delta.y / ticks + 0.5 * GRAVITY * ticks) / keep;
        return new Vec3(delta.x / ticks / keep, vy, delta.z / ticks / keep);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof KrawlEntity) && !(entity instanceof SludgeBomb) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        setPos(hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.05)));
        arm();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        // A direct hit does no damage by itself: the bomb drops at the target's feet and fizzes like any other.
        arm();
    }

    private void arm() {
        if (level().isClientSide || armed()) return;
        setDeltaMovement(Vec3.ZERO);
        entityData.set(FUSE, FUSE_TICKS);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 0.8F, 1.3F);
    }

    @Override
    public void tick() {
        if (!armed()) {
            super.tick();
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.3, getZ(), 1, 0.02, 0.02, 0.02, 0);
                if (tickCount > MAX_FLIGHT_TICKS) discard();
            }
            return;
        }
        // Landed: fall and rest on the ground, but no longer collide with entities.
        baseTick();
        var motion = getDeltaMovement().add(0, -0.04, 0);
        move(MoverType.SELF, motion);
        setDeltaMovement(onGround() ? Vec3.ZERO : motion.scale(0.98));
        if (!(level() instanceof ServerLevel server)) return;
        int left = fuse() - 1;
        entityData.set(FUSE, left);
        server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.5, getZ(), 1, 0.02, 0.02, 0.02, 0.005);
        if (left % 6 == 0) showRing(server);
        if (left <= 0) explode(server);
    }

    /** The blast radius on the ground, so players can see where to step out. */
    private void showRing(ServerLevel server) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI * 2 / 24;
            server.sendParticles(RING, getX() + Math.cos(angle) * RADIUS, getY() + 0.1, getZ() + Math.sin(angle) * RADIUS, 1, 0, 0, 0, 0);
        }
    }

    private void explode(ServerLevel server) {
        Vec3 center = position().add(0, 0.3, 0);
        server.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, 0.6, 0.3, 0.6, 0);
        server.sendParticles(SLUDGE, center.x, center.y, center.z, 40, 1.2, 0.4, 1.2, 0.05);
        server.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 12, 0.8, 0.3, 0.8, 0.03);
        server.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9F, 1.25F);
        var owner = getOwner() instanceof LivingEntity living ? living : null;
        for (var target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS))) {
            if (target instanceof KrawlEntity || target.isSpectator()) continue;
            if (owner != null && (owner.isAlliedTo(target) || !owner.canAttack(target))) continue;
            double distance = Math.sqrt(target.getBoundingBox().distanceToSqr(center));
            if (distance > RADIUS) continue;
            if (server.clip(new ClipContext(center, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            if (target.hurt(damageSources().explosion(this, owner), damageAt(damage, distance))) {
                target.knockback(0.6 * (1 - distance / RADIUS) + 0.2, getX() - target.getX(), getZ() - target.getZ());
            }
        }
        discard();
    }

    /** Full damage at the centre, {@link #EDGE_DAMAGE} of it at the edge of the blast. */
    public static float damageAt(float damage, double distance) {
        double t = Mth.clamp(distance / RADIUS, 0, 1);
        return (float) (damage * (1 - (1 - EDGE_DAMAGE) * t));
    }
}
