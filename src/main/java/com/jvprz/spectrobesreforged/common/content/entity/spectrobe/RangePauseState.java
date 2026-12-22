package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of a scan pause: where the companion stopped and how many ticks remain. Clients only
 * see the synced paused flag on the entity.
 */
final class RangePauseState {

    private final SpectrobeEntity mob;
    private double x, y, z;
    private int ticks;

    RangePauseState(SpectrobeEntity mob) {
        this.mob = mob;
    }

    int ticks() {
        return ticks;
    }

    void setTicks(int ticks) {
        this.ticks = Math.max(0, ticks);
    }

    Vec3 center() {
        return new Vec3(x, y, z);
    }

    void start(int ticks) {
        x = mob.getX();
        y = mob.getY();
        z = mob.getZ();
        setTicks(ticks);
    }

    /** Counts down while paused and holds the companion still; returns true when the pause ends. */
    boolean tick() {
        if (ticks > 0) {
            ticks--;
            mob.getNavigation().stop();
            mob.setDeltaMovement(Vec3.ZERO);
        }
        return ticks <= 0;
    }

    void save(CompoundTag tag) {
        tag.putInt("RangePauseTicks", ticks);
        tag.putDouble("PausedX", x);
        tag.putDouble("PausedY", y);
        tag.putDouble("PausedZ", z);
    }

    void load(CompoundTag tag) {
        if (tag.contains("RangePauseTicks")) setTicks(tag.getInt("RangePauseTicks"));
        if (tag.contains("PausedX")) x = tag.getDouble("PausedX");
        if (tag.contains("PausedY")) y = tag.getDouble("PausedY");
        if (tag.contains("PausedZ")) z = tag.getDouble("PausedZ");
    }
}
