package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Short mutual greetings; follow, scanner, food and mineral fetching have higher priority. */
public final class ChildSocialGoal extends Goal {
    private final SpectrobeEntity mob;
    private ChildSocialGoal peer,candidate;
    private Path approach,candidatePath;
    private Vec3 ownerStart,approachTarget,candidateTarget;
    private long endAt;
    private int nextAllowed,nextSearch,waiting;
    private boolean started,greeted;
    public ChildSocialGoal(SpectrobeEntity mob) {
        this.mob=mob;nextAllowed=mob.tickCount+100+mob.getRandom().nextInt(141);
        setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
    }
    private static boolean ownerResting(SpectrobeEntity mob) {
        Player owner=mob.getOwner().orElse(null);
        return owner!=null &&owner.isAlive() &&!owner.isSpectator() &&!owner.isSprinting()
            &&owner.getDeltaMovement().horizontalDistanceSqr()<.003 &&mob.distanceToSqr(owner)<14
            &&!CompanionLifeGoals.offeredMineral(owner);
    }
    private boolean available(boolean joining) {
        return ChildRoaming.enabled(mob) &&mob.isAlive() &&!mob.isRemoved() &&mob.onGround()
            &&!mob.isRangePaused() &&!mob.hasCarriedMineral() &&mob.getReaction()==0
            &&!mob.isInWater() &&!mob.isInLava() &&!mob.isPassenger() &&mob.getTarget()==null
            &&(mob.getLifeGesture()==0 ||!joining &&started &&mob.getLifeGesture()==2)
            &&ownerResting(mob) &&(!joining ||mob.getNavigation().isDone());
    }
    private boolean ownerStayed() {
        var owner=mob.getOwner().orElse(null);
        return owner!=null &&(ownerStart==null ||owner.position().distanceToSqr(ownerStart)<.16);
    }
    private boolean pairValid() {
        return peer!=null &&peer.peer==this &&peer.mob.socialGoal()==peer
            &&mob.level()==peer.mob.level() &&available(false) &&peer.available(false)
            &&ownerStayed() &&peer.ownerStayed() &&mob.distanceToSqr(peer.mob)<20
            &&mob.hasLineOfSight(peer.mob);
    }
    public boolean interacting() {return started &&peer!=null;}
    @Override public boolean requiresUpdateEveryTick() {return true;}
    @Override public boolean canUse() {
        if(peer!=null)return pairValid();
        if(mob.tickCount<nextAllowed ||mob.tickCount<nextSearch ||!available(true))return false;
        nextSearch=mob.tickCount+20+mob.getRandom().nextInt(21);candidate=null;
        var nearby=mob.level().getEntitiesOfClass(SpectrobeEntity.class,mob.getBoundingBox().inflate(3.5),
            other->other!=mob &&other.socialGoal()!=null &&mob.distanceToSqr(other)<=12.25)
            .stream().sorted(Comparator.comparingDouble(mob::distanceToSqr)).limit(4).toList();
        for(var other:nearby) {
            var goal=other.socialGoal();
            if(goal.peer!=null ||other.tickCount<goal.nextAllowed ||!goal.available(true)
                    ||Math.abs(mob.getY()-other.getY())>.5 ||!mob.hasLineOfSight(other))continue;
            double separation=Math.max(1,(mob.getBbWidth()+other.getBbWidth())*.5+.35);
            Path ours=null,theirs=null;
            Vec3 ourTarget=null,theirTarget=null;
            if(mob.distanceToSqr(other)>(separation+.25)*(separation+.25)) {
                var direction=other.position().subtract(mob.position()).multiply(1,0,1).normalize();
                var middle=mob.position().add(other.position()).scale(.5);
                var first=new Vec3(middle.x-direction.x*separation*.5,mob.getY(),middle.z-direction.z*separation*.5);
                var second=new Vec3(middle.x+direction.x*separation*.5,other.getY(),middle.z+direction.z*separation*.5);
                if(first.distanceToSqr(mob.getOwner().orElseThrow().position())>=14
                    ||second.distanceToSqr(other.getOwner().orElseThrow().position())>=14)continue;
                ours=ChildRoaming.safePath(mob,first);theirs=ChildRoaming.safePath(other,second);
                ourTarget=first;theirTarget=second;
                if(ours==null ||theirs==null)continue;
            }
            candidate=goal;approach=ours;candidatePath=theirs;approachTarget=ourTarget;candidateTarget=theirTarget;return true;
        }
        return false;
    }
    @Override public void start() {
        if(peer==null) {
            if(candidate==null ||candidate.peer!=null ||!available(true) ||!candidate.available(true))return;
            peer=candidate;peer.peer=this;peer.approach=candidatePath;peer.approachTarget=candidateTarget;
            endAt=peer.endAt=mob.level().getGameTime()+60;
            peer.greeted=false;peer.waiting=0;peer.ownerStart=null;
        }
        started=true;greeted=false;waiting=0;
        ownerStart=mob.getOwner().orElseThrow().position();
        mob.getNavigation().stop();
        if(approach!=null)mob.getNavigation().moveTo(approach,.65);
        candidate=null;candidatePath=null;candidateTarget=null;
    }
    @Override public boolean canContinueToUse() {
        return started &&mob.level().getGameTime()<endAt &&pairValid();
    }
    @Override public void tick() {
        if(!pairValid())return;
        if(!peer.started) {if(++waiting>10)endAt=mob.level().getGameTime();return;}
        var other=peer.mob;
        mob.getLookControl().setLookAt(other,18,15);
        double separation=Math.max(1,(mob.getBbWidth()+other.getBbWidth())*.5+.35)+.35;
        if(mob.distanceToSqr(other)<=separation*separation) {
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(mob.getX(),mob.getY(),mob.getZ(),0);
            mob.setLifeGesture(2);
            if(!greeted) {
                greeted=peer.greeted=true;
                if(mob.level() instanceof ServerLevel level)for(var child:List.of(mob,other))
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,child.getX(),child.getY()+child.getBbHeight()*.85,
                            child.getZ(),2,.12,.12,.12,0);
            }
        } else if(approachTarget!=null &&mob.getNavigation().isDone()
                &&mob.position().distanceToSqr(approachTarget)<2.25) {
            // Block paths stop at a generous waypoint radius. Finish only the final safe fraction
            // of a block, without replacing normal navigation or cutting across hazards.
            boolean safe=true;
            for(double fraction:new double[]{.25,.5,.75,1})
                if(!ChildRoaming.safeFeet(mob,net.minecraft.core.BlockPos.containing(mob.position().lerp(approachTarget,fraction)))) {
                    safe=false;break;
                }
            if(safe)mob.getMoveControl().setWantedPosition(approachTarget.x,approachTarget.y,approachTarget.z,.65);
        }
    }
    @Override public void stop() {
        boolean happy=started &&greeted &&mob.level().getGameTime()>=endAt &&available(false) &&ownerStayed();
        var other=peer;
        if(other!=null &&other.peer==this) {
            other.peer=null;
            other.nextAllowed=other.mob.tickCount+600+other.mob.getRandom().nextInt(401);
        }
        peer=null;candidate=null;candidatePath=null;approach=null;approachTarget=null;candidateTarget=null;
        if(started) {
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(mob.getX(),mob.getY(),mob.getZ(),0);
            if(mob.getLifeGesture()==2)mob.setLifeGesture(0);
        }
        started=false;ownerStart=null;greeted=false;
        nextAllowed=mob.tickCount+600+mob.getRandom().nextInt(401);
        if(happy)mob.reactToCare(false,false);
    }
}
