package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * Where a companion may reappear next to its owner. Like vanilla pets it only lands on a walkable block
 * beside an owner who is standing on something, so it never drops into the air, a wall or a hazard.
 */
public final class CompanionPlacement {

    private CompanionPlacement() {}

    /** The owner stands on solid footing: not flying, gliding, falling or riding something airborne. */
    public static boolean ownerGrounded(Player owner) {
        if (owner.getAbilities().flying || owner.isFallFlying()) return false;
        Entity base = owner.isPassenger() ? owner.getRootVehicle() : owner;
        return base.onGround();
    }

    /** A walkable spot within 3 blocks of the owner, close to the owner's height, that fits the companion. */
    public static Vec3 safeSpotNear(SpectrobeEntity mob, Player owner) {
        BlockPos base = owner.blockPosition();
        for (int r = 1; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy : new int[] { 0, 1, -1, 2, -2 }) {
                        BlockPos feet = base.offset(dx, dy, dz);
                        if (fits(mob, feet)) return Vec3.atBottomCenterOf(feet);
                    }
                }
            }
        }
        return null;
    }

    static boolean fits(SpectrobeEntity mob, BlockPos feet) {
        var level = mob.level();
        if (!level.isLoaded(feet)) return false;
        if (WalkNodeEvaluator.getPathTypeStatic(mob, feet.mutable()) != PathType.WALKABLE) return false;
        if (level.getBlockState(feet.below()).getBlock() instanceof LeavesBlock) return false;
        Vec3 target = Vec3.atBottomCenterOf(feet);
        return level.noCollision(mob, mob.getBoundingBox().move(target.subtract(mob.position())));
    }

    /**
     * Moves the companion beside its owner when that is safe. Returns {@code false}, leaving it where it is,
     * while the owner is airborne or no spot nearby fits.
     */
    public static boolean teleportNear(SpectrobeEntity mob, Player owner) {
        if (!ownerGrounded(owner) || mob.level() != owner.level()) return false;
        Vec3 spot = safeSpotNear(mob, owner);
        if (spot == null) return false;
        mob.getNavigation().stop();
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        mob.moveTo(spot.x, spot.y, spot.z, owner.getYRot(), 0);
        return true;
    }
}
