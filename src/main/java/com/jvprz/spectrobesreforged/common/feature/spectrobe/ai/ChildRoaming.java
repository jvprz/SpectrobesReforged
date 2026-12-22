package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Small optional detours, never a replacement for catching up, scanning or mineral delivery. */
public final class ChildRoaming {
    private ChildRoaming() {}
    public static boolean enabled(SpectrobeEntity mob) {
        return Config.livingCompanions() &&mob.getStage()==SpectrobeStage.CHILD;
    }
    public static boolean available(SpectrobeEntity mob) {
        return enabled(mob) &&!mob.isRangePaused() &&!mob.hasCarriedMineral()
                &&mob.getReaction()==0 &&mob.getLifeGesture()==0 &&!mob.isInWater()
                &&!mob.isInLava() &&!mob.isPassenger();
    }
    public static boolean safeFeet(SpectrobeEntity mob,BlockPos feet) {
        var level=mob.level();
        if(!level.hasChunkAt(feet)||!level.hasChunkAt(feet.below()))return false;
        for(var pos:new BlockPos[]{feet.below(),feet,feet.above()}) {
            var state=level.getBlockState(pos);
            if(!state.getFluidState().isEmpty() ||state.is(BlockTags.FIRE) ||state.is(Blocks.MAGMA_BLOCK)
                    ||state.is(Blocks.CACTUS) ||state.is(Blocks.SWEET_BERRY_BUSH) ||state.is(Blocks.POWDER_SNOW)
                    ||state.is(Blocks.CAMPFIRE) ||state.is(Blocks.SOUL_CAMPFIRE) ||state.is(Blocks.WITHER_ROSE))return false;
        }
        if(!level.getBlockState(feet.below()).isFaceSturdy(level,feet.below(),Direction.UP))return false;
        var target=Vec3.atBottomCenterOf(feet);
        return level.noCollision(mob,mob.getBoundingBox().move(target.subtract(mob.position())));
    }
    public static Path safePath(SpectrobeEntity mob,Vec3 target) {
        if(!safeFeet(mob,BlockPos.containing(target)))return null;
        var path=mob.getNavigation().createPath(target.x,target.y,target.z,0);
        if(path==null ||!path.canReach())return null;
        int lastY=mob.blockPosition().getY();
        for(int i=0;i<path.getNodeCount();i++) {
            var node=path.getNode(i);
            if(lastY-node.y>1 ||!safeFeet(mob,new BlockPos(node.x,node.y,node.z)))return null;
            lastY=node.y;
        }
        return path;
    }
}
