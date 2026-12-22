package com.jvprz.spectrobesreforged.common.feature.incubator.logic;

import com.jvprz.spectrobesreforged.common.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Particle effects of the incubator: awakening notes and the final transfer to the player. */
public final class IncubatorEffects {

    private IncubatorEffects() {}

    /**
     * Visual center of the two-block incubator. The block entity lives in the foot block and
     * the head block sits to the left of the facing direction.
     */
    public static Vec3 center(BlockPos footPos, Direction facing) {
        BlockPos headPos = footPos.relative(facing.getCounterClockWise());
        return Vec3.atCenterOf(footPos).add(Vec3.atCenterOf(headPos)).scale(0.5).add(0.0, 0.65, 0.0);
    }

    /** Center used when the block state has no facing (should not happen in normal play). */
    public static Vec3 center(BlockPos footPos) {
        return Vec3.atCenterOf(footPos).add(0.0, 0.65, 0.0);
    }

    /**
     * Position of the transfer packet on a given tick: smoothstep travel from {@code start} to
     * {@code end} with a small spiral that grows mid-way and closes again at the player.
     */
    public static Vec3 transferPosition(Vec3 start, Vec3 end, int tick, int durationTicks) {
        double progress = Math.min(1.0, (double) tick / durationTicks);
        double easedProgress = progress * progress * (3.0 - 2.0 * progress);
        Vec3 direction = end.subtract(start);
        Vec3 position = start.add(direction.scale(easedProgress));

        Vec3 horizontalSide = new Vec3(-direction.z, 0.0, direction.x);
        if (horizontalSide.lengthSqr() > 0.0001) {
            horizontalSide = horizontalSide.normalize();
            double spiralAngle = tick * 0.8;
            double spiralRadius = Math.sin(progress * Math.PI) * 0.18;
            position = position.add(horizontalSide.scale(Math.cos(spiralAngle) * spiralRadius));
            position = position.add(0.0, Math.sin(spiralAngle) * spiralRadius, 0.0);
        }
        return position;
    }

    public static void transferPacket(ServerLevel level, Vec3 position) {
        level.sendParticles(
            ModParticles.SPECTROBE_TRANSFER.get(),
            position.x,
            position.y,
            position.z,
            1,
            0.0,
            0.0,
            0.0,
            0.0
        );
    }

    public static void transferLaunch(ServerLevel level, Vec3 start) {
        level.sendParticles(
            ModParticles.SPECTROBE_TRANSFER.get(),
            start.x,
            start.y,
            start.z,
            4,
            0.14,
            0.12,
            0.14,
            0.01
        );
    }

    public static void transferArrival(ServerLevel level, Vec3 end) {
        level.sendParticles(ModParticles.SPECTROBE_TRANSFER.get(), end.x, end.y, end.z, 6, 0.16, 0.25, 0.16, 0.015);
    }

    /**
     * Sparse musical notes around the incubator while it listens. Count and spread grow slightly
     * with the captured frequency; nothing is shown while no sound is captured.
     */
    public static void awakeningNotes(ServerLevel level, Vec3 center, int capturedFrequency) {
        if (capturedFrequency <= 0) {
            return;
        }
        int particleCount;
        if (capturedFrequency <= 5) {
            particleCount = 1;
        } else if (capturedFrequency <= 10) {
            particleCount = level.random.nextBoolean() ? 1 : 2;
        } else {
            particleCount = 2;
        }

        double horizontalRadius = 0.65 + capturedFrequency / 32.0;
        for (int i = 0; i < particleCount; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double radius = horizontalRadius * (0.65 + level.random.nextDouble() * 0.35);
            double x = center.x + Math.cos(angle) * radius;
            double y = center.y + level.random.nextDouble() * 0.45;
            double z = center.z + Math.sin(angle) * radius;
            // The particle provider picks one of the two note sprites and moves it upwards.
            level.sendParticles(ModParticles.DIGITAL_NOTE.get(), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
