package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.CompanionProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Low flight for species whose profile has a {@code hover} range. The companion drifts between that range's
 * heights above whatever it is crossing (looking a little ahead so it rises before steps), and before a scan it
 * glides down and only starts scanning once it has landed. Walking species never touch this.
 */
final class CompanionHover {

    /** Ground farther below than this (blocks past the top of the range) is treated as a drop: it sinks. */
    private static final double PROBE_MARGIN = 2.5;
    private static final double RISE = 0.10, SINK = 0.08, LAND = 0.11;
    /** Block friction of stone: with the air's own 0.91 a hovering companion keeps what a walker keeps. */
    private static final double GRIP = 0.6;
    private static final int LANDING_TIMEOUT = 50;

    private final SpectrobeEntity mob;
    private double groundY = Double.NaN;
    private int pendingScanTicks, landingTicks;

    CompanionHover(SpectrobeEntity mob) {
        this.mob = mob;
    }

    private CompanionProfile.Hover range() {
        return mob.companionProfile().hover();
    }

    /** Flight is possible right now: a flying species, free, out of liquids and not held by a scan. */
    boolean active() {
        return range() != null && !mob.isPassenger() && !mob.isInLiquid() && !mob.isRangePaused() && mob.isAlive();
    }

    /** Airborne under its own power (the navigation and air speed use this). */
    boolean flying() {
        return active() && mob.isNoGravity() && !Double.isNaN(groundY);
    }

    boolean landingForScan() {
        return pendingScanTicks > 0;
    }

    double groundY() {
        return Double.isNaN(groundY) ? mob.getY() : groundY;
    }

    /**
     * Called when a scan is requested. A flying companion first glides down and starts the scan on landing;
     * returns {@code false} when the scan can start straight away.
     */
    boolean deferScan(int ticks) {
        if (!active() || mob.onGround()) return false;
        Double ground = probe();
        if (ground == null || mob.getY() - ground < 0.15) return false;
        pendingScanTicks = Math.max(1, ticks);
        landingTicks = LANDING_TIMEOUT;
        return true;
    }

    void cancelScan() {
        pendingScanTicks = 0;
    }

    /** Server tick, before movement is applied. */
    void tick() {
        if (range() == null) return;
        if (!active()) {
            // Scanning, swimming or riding: plain gravity so it stands, floats or sits normally.
            if (mob.isNoGravity()) mob.setNoGravity(false);
            groundY = Double.NaN;
            if (pendingScanTicks > 0 && !mob.isRangePaused()) land();
            return;
        }
        Double ground = probe();
        groundY = ground == null ? Double.NaN : ground;
        Vec3 motion = mob.getDeltaMovement();

        if (pendingScanTicks > 0) {
            mob.setNoGravity(true);
            mob.getNavigation().stop();
            double above = ground == null ? 1 : mob.getY() - ground;
            if (above <= 0.06 || mob.onGround() || --landingTicks <= 0) {
                land();
                return;
            }
            // A controlled glide: eases in as it nears the ground instead of dropping.
            double vy = -Math.min(LAND, Math.max(0.03, above * 0.18));
            mob.setDeltaMovement(motion.x * 0.6, vy, motion.z * 0.6);
            mob.resetFallDistance();
            return;
        }

        if (ground == null) {
            // Over a drop deeper than its flight range: sink with normal gravity until ground is in range.
            if (mob.isNoGravity()) mob.setNoGravity(false);
            return;
        }
        mob.setNoGravity(true);
        var hover = range();
        double t = (mob.tickCount + (mob.getUUID().getLeastSignificantBits() & 1023)) / 20.0;
        // Two slow waves pick a cruising height inside the range; a small fast bob keeps it alive.
        double wave = 0.5 + 0.35 * Math.sin(t * 0.21) + 0.15 * Math.sin(t * 0.53 + 1.7);
        double height = hover.min() + (hover.max() - hover.min()) * Mth.clamp(wave, 0, 1) + 0.06 * Math.sin(t * 2.4);
        double vy = Mth.clamp((ground + height - mob.getY()) * 0.12, -SINK, RISE);
        // Air only slows sideways motion by 9% a tick, so it kept gliding straight for blocks after following
        // stopped and turned late. This adds the grip of walking on stone (vanilla keeps 0.6 x 0.91 a tick).
        mob.setDeltaMovement(motion.x * GRIP, vy, motion.z * GRIP);
        mob.resetFallDistance();
    }

    private void land() {
        int ticks = pendingScanTicks;
        pendingScanTicks = 0;
        mob.setNoGravity(false);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.beginRangePause(ticks);
    }

    /** Top of the highest surface under the companion or slightly ahead of it, within reach of its flight. */
    private Double probe() {
        double depth = range().max() + PROBE_MARGIN;
        Vec3 motion = mob.getDeltaMovement();
        Double here = surfaceBelow(mob.getX(), mob.getZ(), depth);
        Double ahead = surfaceBelow(mob.getX() + motion.x * 6, mob.getZ() + motion.z * 6, depth);
        if (here == null) return ahead;
        return ahead == null ? here : Math.max(here, ahead);
    }

    private Double surfaceBelow(double x, double z, double depth) {
        var level = mob.level();
        double top = mob.getY() + 0.5;
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, top, z).mutable();
        int bottom = Mth.floor(mob.getY() - depth);
        for (; pos.getY() >= bottom && pos.getY() >= level.getMinBuildHeight(); pos.move(Direction.DOWN)) {
            if (!level.isLoaded(pos)) return null;
            var state = level.getBlockState(pos);
            var fluid = state.getFluidState();
            if (!fluid.isEmpty()) return pos.getY() + (double) fluid.getHeight(level, pos);
            var shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double surface = pos.getY() + shape.max(Direction.Axis.Y);
                if (surface <= top) return surface;
            }
        }
        return null;
    }
}
