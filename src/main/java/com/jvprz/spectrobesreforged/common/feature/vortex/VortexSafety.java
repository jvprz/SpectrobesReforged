package com.jvprz.spectrobesreforged.common.feature.vortex;

import com.jvprz.spectrobesreforged.common.config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Keeps vortices from becoming a nuisance while Spectrobes cannot fight yet: a player's home (their
 * respawn point) is a safe zone, and natural discovery is less likely during the day.
 */
public final class VortexSafety {

    private VortexSafety() {}

    /** Whether {@code pos} lies inside {@code player}'s safe zone around their bed or respawn anchor. */
    public static boolean inSafeZone(ServerPlayer player, BlockPos pos) {
        if (com.jvprz.spectrobesreforged.common.feature.cube.CubeAuras.near(player.level(), pos, com.jvprz.spectrobesreforged.common.feature.cube.PrismCube.UPSILON)) return true;
        int radius = Config.safeRadius();
        if (radius <= 0) return false;
        var home = player.getRespawnPosition();
        return home != null &&
            player.getRespawnDimension().equals(player.level().dimension()) &&
            home.distSqr(pos) <= (double) radius * radius;
    }

    /** Whether {@code pos} lies inside any player's safe zone in this level. */
    public static boolean inAnySafeZone(ServerLevel level, BlockPos pos) {
        if (com.jvprz.spectrobesreforged.common.feature.cube.CubeAuras.near(level, pos, com.jvprz.spectrobesreforged.common.feature.cube.PrismCube.UPSILON)) return true;
        for (var player : level.players()) if (inSafeZone(player, pos)) return true;
        return false;
    }

    /** The configured attempt chance, reduced during the day unless a thunderstorm darkens the sky. */
    public static double discoveryChance(ServerLevel level) {
        double chance = Config.discoveryChance();
        return level.isDay() && !level.isThundering() ? chance * Config.dayDiscoveryMultiplier() : chance;
    }
}
