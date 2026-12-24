package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Core companion goals: staying put while scanning, following the owner and looking around. */
public final class CompanionBaseGoals {

    private CompanionBaseGoals() {}

    /** Keeps a scanning companion on the spot where the scan started. */
    public static final class HoldRangePause extends Goal {

        private final SpectrobeEntity mob;

        public HoldRangePause(SpectrobeEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isRangePaused();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isRangePaused() && mob.getRangePauseTicks() > 0;
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            mob.getNavigation().stop();
            mob.setDeltaMovement(Vec3.ZERO);

            Vec3 center = mob.getPausedCenter();
            if (mob.distanceToSqr(center.x, center.y, center.z) > 0.09D) {
                mob.teleportTo(center.x, center.y, center.z);
            }
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }

    /** Follows beside the owner, with a loose, per-companion offset while living companions roam. */
    public static final class FollowOwnerSide extends Goal {

        /** Teleport when farther than this (blocks), or when the path cannot reach an owner this much higher or lower. */
        static final double TELEPORT_DISTANCE = 20, UNREACHABLE_HEIGHT = 3;
        static final int UNREACHABLE_TICKS = 60, TELEPORT_COOLDOWN = 40, RETRY_TICKS = 20;

        private final SpectrobeEntity mob;
        private final double speed;
        private Player owner;
        private int recalcTime, nextOffsetChange, teleportCooldown, stuckTicks;
        private double sideOffset = 1.5, forwardOffset;

        public FollowOwnerSide(SpectrobeEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.isRangePaused()) return false;

            this.owner = mob.getOwner().orElse(null);
            if (owner == null || !owner.isAlive() || owner.isSpectator()) return false;
            return mob.distanceTo(owner) > (Config.livingCompanions() ? 4.0F : 3.0F);
        }

        @Override
        public boolean canContinueToUse() {
            if (mob.isRangePaused()) return false;
            if (owner == null || !owner.isAlive()) return false;
            return mob.distanceTo(owner) > (Config.livingCompanions() ? 2.6F : 2.0F);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            recalcTime = 0;
            stuckTicks = 0;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
            owner = null;
        }

        @Override
        public void tick() {
            if (owner == null || mob.isRangePaused()) return;
            if (teleportCooldown > 0) teleportCooldown--;

            // Teleport only beside a grounded owner, onto a walkable spot: never into the air (an owner
            // flying, gliding or pillaring up), and never every tick. While the owner is airborne the
            // companion keeps following on the ground below and catches up once they land.
            boolean far = mob.distanceToSqr(owner) > TELEPORT_DISTANCE * TELEPORT_DISTANCE;
            boolean unreachable =
                stuckTicks >= UNREACHABLE_TICKS && Math.abs(owner.getY() - mob.getY()) > UNREACHABLE_HEIGHT;
            if ((far || unreachable) && teleportCooldown == 0) {
                if (CompanionPlacement.teleportNear(mob, owner)) {
                    stuckTicks = 0;
                    recalcTime = 0;
                    teleportCooldown = TELEPORT_COOLDOWN;
                    return;
                }
                teleportCooldown = RETRY_TICKS;
            }

            // Count time spent unable to reach the owner (blocked path, owner up a pillar or a cliff).
            var current = mob.getNavigation().getPath();
            boolean reaching = current != null && current.canReach() && !mob.getNavigation().isStuck();
            stuckTicks = reaching ? 0 : stuckTicks + 1;

            if (--recalcTime <= 0) {
                recalcTime = Config.livingCompanions() ? 8 : 10;

                Vec3 look = Vec3.directionFromRotation(0, owner.getYRot());
                Vec3 side = new Vec3(-look.z, 0, look.x);
                Vec3 targetPos = owner.position().add(side.scale(1.5));
                if (
                    ChildRoaming.available(mob) &&
                    !CompanionLifeGoals.offeredMineral(owner) &&
                    mob.distanceToSqr(owner) < 100
                ) {
                    if (mob.tickCount >= nextOffsetChange) {
                        nextOffsetChange = mob.tickCount + 80 + mob.getRandom().nextInt(81);
                        double sign = (mob.getUUID().getLeastSignificantBits() & 1) == 0 ? 1 : -1;
                        sideOffset = sign * (1.2 + mob.getRandom().nextDouble() * 1.2);
                        forwardOffset = -.8 + mob.getRandom().nextDouble() * 1.2;
                    }
                    var looseTarget = owner.position().add(side.scale(sideOffset)).add(look.scale(forwardOffset));
                    var path = ChildRoaming.safePath(mob, looseTarget);
                    if (path != null) {
                        mob.getNavigation().moveTo(path, mob.companionProfile().temperament().followSpeed(mob.distanceTo(owner)));
                        return;
                    }
                }

                mob.getNavigation().moveTo(
                    targetPos.x,
                    targetPos.y,
                    targetPos.z,
                    Config.livingCompanions()
                        ? mob.companionProfile().temperament().followSpeed(mob.distanceTo(owner))
                        : speed
                );
            }
        }
    }

    /** Looks at nearby players, except while scanning. */
    public static final class LookAtPlayer extends LookAtPlayerGoal {

        private final SpectrobeEntity spectrobe;

        public LookAtPlayer(SpectrobeEntity spectrobe, Class<? extends Player> lookAtType, float lookDistance) {
            super(spectrobe, lookAtType, lookDistance);
            this.spectrobe = spectrobe;
        }

        @Override
        public boolean canUse() {
            return !spectrobe.isRangePaused() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !spectrobe.isRangePaused() && super.canContinueToUse();
        }

        @Override
        public void stop() {
            super.stop();
            spectrobe.setXRot(0.0F);
        }
    }

    /** Looks around idly, except while scanning. */
    public static final class RandomLookAround extends RandomLookAroundGoal {

        private final SpectrobeEntity spectrobe;

        public RandomLookAround(SpectrobeEntity spectrobe) {
            super(spectrobe);
            this.spectrobe = spectrobe;
        }

        @Override
        public boolean canUse() {
            return !spectrobe.isRangePaused() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !spectrobe.isRangePaused() && super.canContinueToUse();
        }
    }
}
