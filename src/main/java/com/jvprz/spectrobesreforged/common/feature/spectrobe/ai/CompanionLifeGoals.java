package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import java.util.EnumSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** Server-owned cosmetic behavior. Scanner pause always wins over these goals. */
public final class CompanionLifeGoals {

    private CompanionLifeGoals() {}

    private static final TagKey<Item> MINERALS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("spectrobesreforged", "minerals")
    );

    public static boolean offeredMineral(Player owner) {
        return owner != null && (owner.getMainHandItem().is(MINERALS) || owner.getOffhandItem().is(MINERALS));
    }

    private static Player nearbyOwner(SpectrobeEntity mob, double range) {
        Player owner = mob.getOwner().orElse(null);
        return Config.livingCompanions() &&
            !mob.isRangePaused() &&
            owner != null &&
            owner.isAlive() &&
            !owner.isSpectator() &&
            mob.distanceToSqr(owner) <= range * range
            ? owner
            : null;
    }

    private static boolean resting(Player owner) {
        return owner != null && owner.getDeltaMovement().horizontalDistanceSqr() < .003 && !owner.isSprinting();
    }

    public static final class KomainuEatingPause extends Goal {

        private final SpectrobeEntity mob;

        public KomainuEatingPause(SpectrobeEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return (
                Config.livingCompanions() &&
                mob.hasExtendedMovement() &&
                mob.getReaction() == 2 &&
                !mob.hasCarriedMineral() &&
                !mob.isRangePaused()
            );
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            mob.getNavigation().stop();
        }
    }

    public static final class WatchMineral extends Goal {

        private final SpectrobeEntity mob;
        private Player owner;

        public WatchMineral(SpectrobeEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            owner = nearbyOwner(mob, 8);
            return !mob.hasCarriedMineral() &&offeredMineral(owner);
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.hasCarriedMineral() &&nearbyOwner(mob, 8) == owner && offeredMineral(owner);
        }

        @Override
        public void start() {
            mob.setLifeGesture(2);
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(owner, 25, 20);
        }

        @Override
        public void stop() {
            if (mob.getLifeGesture() == 2) mob.setLifeGesture(0);
            owner = null;
        }
    }

    /** A single authored hop, with no extra physical impulse or terrain/path changes. */
    public static final class KomainuPlayfulJump extends Goal {

        private final SpectrobeEntity mob;
        private int remaining, nextAllowed;

        public KomainuPlayfulJump(SpectrobeEntity mob) {
            this.mob = mob;
            nextAllowed = 400 + mob.getRandom().nextInt(401);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean safeToPlay() {
            var owner = nearbyOwner(mob, 4);
            return (
                mob.hasExtendedMovement() &&
                resting(owner) &&
                !offeredMineral(owner) &&
                mob.onGround() &&
                !mob.isInWater() &&
                !mob.isInLava() &&
                !mob.isPassenger() &&
                !mob.hasCarriedMineral() &&
                mob.getReaction() == 0 &&
                mob.getNavigation().isDone()
            );
        }

        @Override
        public boolean canUse() {
            return (
                mob.tickCount >= nextAllowed &&
                safeToPlay() &&
                mob.getLifeGesture() == 0 &&
                mob.getRandom().nextInt(40) == 0
            );
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return remaining > 0 && safeToPlay();
        }

        @Override
        public void start() {
            remaining = 25;
            mob.getNavigation().stop();
            mob.setLifeGesture(3);
        }

        @Override
        public void tick() {
            remaining--;
        }

        @Override
        public void stop() {
            if (mob.getLifeGesture() == 3) mob.setLifeGesture(0);
            nextAllowed = mob.tickCount + 600 + mob.getRandom().nextInt(601);
        }
    }

    public static final class CuriousPause extends Goal {

        private final SpectrobeEntity mob;
        private int remaining, nextAllowed;
        private Vec3 target;

        public CuriousPause(SpectrobeEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player owner = nearbyOwner(mob, 4.5);
            return (
                mob.tickCount >= nextAllowed &&
                !mob.hasCarriedMineral() &&mob.getReaction()==0 &&
                resting(owner) &&
                !offeredMineral(owner) &&
                mob.getNavigation().isDone() &&
                !mob.isInWater() &&
                mob.getRandom().nextInt(40) == 0
            );
        }

        @Override
        public boolean canContinueToUse() {
            Player owner = nearbyOwner(mob, 5);
            return remaining > 0 &&!mob.hasCarriedMineral() &&mob.getReaction()==0 && resting(owner) && !offeredMineral(owner);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            remaining = mob.hasDetailedCompanionRig() ? 50 : 24 + mob.getRandom().nextInt(20);
            if (mob.hasExtendedMovement() && mob.getRandom().nextInt(3) == 0) mob.companionCry(.98F);
            mob.getNavigation().stop();
            mob.setLifeGesture(1);
            target = mob
                .position()
                .add(mob.getRandom().nextDouble() * 3 - 1.5, .25, mob.getRandom().nextDouble() * 3 - 1.5);
        }

        @Override
        public void tick() {
            remaining--;
            mob.getLookControl().setLookAt(target.x, target.y, target.z, 12, 12);
        }

        @Override
        public void stop() {
            if (mob.getLifeGesture() == 1) mob.setLifeGesture(0);
            nextAllowed =
                mob.tickCount +
                mob.companionProfile().temperament().curiosityInterval() +
                mob.getRandom().nextInt(80);
        }
    }

    public static final class NearbyStroll extends Goal {

        private final SpectrobeEntity mob;
        private Vec3 target;
        private net.minecraft.world.level.pathfinder.Path path;
        private int remaining, nextAllowed;

        public NearbyStroll(SpectrobeEntity mob) {
            this.mob = mob;
            nextAllowed=ChildRoaming.enabled(mob)?20+mob.getRandom().nextInt(41):0;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player owner = nearbyOwner(mob, 4);
            boolean roaming=ChildRoaming.enabled(mob);
            if(mob.tickCount<nextAllowed ||owner==null ||offeredMineral(owner)
                    ||mob.isInWater() ||!mob.getNavigation().isDone())return false;
            if(roaming) {
                if(!ChildRoaming.available(mob))return false;
                nextAllowed=mob.tickCount+30+mob.getRandom().nextInt(51);
                // Independent short destinations, not a constant orbit around the player.
                for(int attempt=0;attempt<6;attempt++) {
                    double angle=mob.getRandom().nextDouble()*Math.PI*2;
                    double radius=1.4+mob.getRandom().nextDouble()*1.8;
                    var candidate=net.minecraft.core.BlockPos.containing(owner.position().add(Math.cos(angle)*radius,0,Math.sin(angle)*radius));
                    for(int dy:new int[]{0,1,-1}) {
                        target=Vec3.atBottomCenterOf(candidate.offset(0,dy,0));
                        if(target.distanceToSqr(owner.position())>16 ||target.distanceToSqr(mob.position())<=.8)continue;
                        path=ChildRoaming.safePath(mob,target);
                        if(path!=null)return true;
                    }
                }
                return false;
            }
            if(!resting(owner) ||mob.getRandom().nextInt(45)!=0)return false;
            path=null;
            target = LandRandomPos.getPos(mob, 3, 2);
            return target!=null &&target.distanceToSqr(owner.position())<=16
                    &&target.distanceToSqr(mob.position())>.8
                    &&mob.level().getFluidState(net.minecraft.core.BlockPos.containing(target)).isEmpty();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            remaining = 70;
            if(ChildRoaming.enabled(mob) &&path!=null) {
                mob.getNavigation().moveTo(path,.72*mob.companionProfile().temperament().pace());
                return;
            }
            mob.getNavigation().moveTo(
                target.x,
                target.y,
                target.z,
                .65 * mob.companionProfile().temperament().pace()
            );
        }

        @Override
        public boolean canContinueToUse() {
            Player owner = nearbyOwner(mob, 5);
            return remaining>0 &&owner!=null &&!offeredMineral(owner) &&!mob.getNavigation().isDone()
                    &&(ChildRoaming.enabled(mob)?ChildRoaming.available(mob)
                        &&target.distanceToSqr(owner.position())<=25:resting(owner));
        }

        @Override
        public void tick() {
            remaining--;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
            path=null;
            nextAllowed=mob.tickCount+(ChildRoaming.enabled(mob)
                    ?Math.max(35,mob.companionProfile().temperament().strollInterval()/2)
                    :mob.companionProfile().temperament().strollInterval())+mob.getRandom().nextInt(80);
        }
    }
}
