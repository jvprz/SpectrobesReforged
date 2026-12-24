package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ground navigation that also works while a flying companion hovers: paths are still planned over the ground,
 * but waypoints count as reached by the ground position below the companion, and the path keeps updating in
 * the air. For walking companions it behaves exactly like {@link GroundPathNavigation}.
 */
final class CompanionNavigation extends GroundPathNavigation {

    private final SpectrobeEntity spectrobe;

    CompanionNavigation(SpectrobeEntity spectrobe, Level level) {
        super(spectrobe, level);
        this.spectrobe = spectrobe;
    }

    private boolean flying() {
        return spectrobe != null && spectrobe.isHovering();
    }

    @Override
    protected boolean canUpdatePath() {
        return flying() || super.canUpdatePath();
    }

    @Override
    protected Vec3 getTempMobPos() {
        return flying() ? new Vec3(mob.getX(), Math.floor(spectrobe.hoverGroundY() + 0.5), mob.getZ()) : super.getTempMobPos();
    }

    @Override
    protected void followThePath() {
        if (!flying()) {
            super.followThePath();
            return;
        }
        Vec3 position = getTempMobPos();
        maxDistanceToWaypoint = mob.getBbWidth() > 0.75F ? mob.getBbWidth() / 2.0F : 0.75F - mob.getBbWidth() / 2.0F;
        Vec3i next = path.getNextNodePos();
        boolean reached =
            Math.abs(mob.getX() - (next.getX() + 0.5)) < maxDistanceToWaypoint &&
            Math.abs(mob.getZ() - (next.getZ() + 0.5)) < maxDistanceToWaypoint &&
            Math.abs(position.y - next.getY()) < 1.5;
        if (reached) path.advance();
        doStuckDetection(position);
    }
}
