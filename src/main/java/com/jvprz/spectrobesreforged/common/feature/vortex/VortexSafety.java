package com.jvprz.spectrobesreforged.common.feature.vortex;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeAuras;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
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
        if (CubeAuras.near(player.level(), pos, PrismCube.UPSILON)) return true;
        int radius = Config.safeRadius();
        if (radius <= 0) return false;
        var home = player.getRespawnPosition();
        return home != null &&
            player.getRespawnDimension().equals(player.level().dimension()) &&
            home.distSqr(pos) <= (double) radius * radius;
    }

    /** Whether {@code pos} lies inside any player's safe zone in this level. */
    public static boolean inAnySafeZone(ServerLevel level, BlockPos pos) {
        if (CubeAuras.near(level, pos, PrismCube.UPSILON)) return true;
        for (var player : level.players()) if (inSafeZone(player, pos)) return true;
        return false;
    }

    /** The configured attempt chance, reduced during the day unless a thunderstorm darkens the sky. */
    public static double discoveryChance(ServerLevel level) {
        double chance = Config.discoveryChance();
        return calmDay(level) ? chance * Config.dayDiscoveryMultiplier() : chance;
    }

    private static boolean calmDay(ServerLevel level) {
        return level.isDay() && !level.isThundering();
    }

    /** Beyond the no-vortex zone around home, discovery stays halved up to this distance from the respawn point. */
    public static final int HOME_BAND = 128;
    public static final double HOME_BAND_MULTIPLIER = 0.5;
    /** Lit campfires calm vortices and lit soul campfires attract them within this radius. */
    public static final int CAMPFIRE_RADIUS = 32;
    public static final double CAMPFIRE_MULTIPLIER = 0.25;
    public static final double SOUL_CAMPFIRE_MULTIPLIER = 3.0;
    /** Players idle for this long get no new vortices. */
    public static final long AFK_MILLIS = 60_000;
    /** Sky light at the eyes at or below this counts as being under a roof or in a cave. */
    public static final int ENCLOSED_SKY_LIGHT = 7;

    /** Lit campfires near a position: normal ones calm vortices, soul ones attract them. */
    public record Fires(boolean campfire, boolean soul) {
        /** Only soul campfires around: vortices are attracted. Both kinds cancel each other out. */
        public boolean attracting() {
            return soul && !campfire;
        }

        public boolean calming() {
            return campfire && !soul;
        }
    }

    /** Finds lit campfires within {@link #CAMPFIRE_RADIUS} through the loaded chunks' block entities. */
    public static Fires fires(ServerLevel level, BlockPos center) {
        boolean campfire = false, soul = false;
        int chunks = (CAMPFIRE_RADIUS >> 4) + 1;
        int cx = center.getX() >> 4, cz = center.getZ() >> 4;
        double reach = (double) CAMPFIRE_RADIUS * CAMPFIRE_RADIUS;
        for (int x = cx - chunks; x <= cx + chunks; x++)
            for (int z = cz - chunks; z <= cz + chunks; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity)) continue;
                    var state = entity.getBlockState();
                    if (!state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT) || entity.getBlockPos().distSqr(center) > reach) continue;
                    if (state.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE)) soul = true;
                    else campfire = true;
                }
            }
        return new Fires(campfire, soul);
    }

    /** Discovery multiplier from the distance to home: halved in the band just outside the no-vortex zone. */
    public static double homeMultiplier(ServerPlayer player) {
        var home = player.getRespawnPosition();
        if (home == null || !player.getRespawnDimension().equals(player.level().dimension())) return 1;
        return home.distSqr(player.blockPosition()) <= (double) HOME_BAND * HOME_BAND ? HOME_BAND_MULTIPLIER : 1;
    }

    /**
     * Chance of one discovery check: the configured chance, halved by day, cut by a lit campfire, tripled by a
     * lit soul campfire (which also ignores the day), and halved near home. Pure, so it can be unit tested.
     */
    public static double chance(double base, boolean calmDay, double dayMultiplier, Fires fires, double home) {
        double chance = base;
        if (calmDay && !fires.attracting()) chance *= dayMultiplier;
        if (fires.calming()) chance *= CAMPFIRE_MULTIPLIER;
        if (fires.attracting()) chance *= SOUL_CAMPFIRE_MULTIPLIER;
        return Math.min(1, chance * home);
    }

    /** The discovery chance for this player right now, with day, campfires and home taken into account. */
    public static double discoveryChance(ServerLevel level, ServerPlayer player) {
        return discoveryChance(level, player, fires(level, player.blockPosition()));
    }

    /** The same, with the campfires around the player already looked up. */
    public static double discoveryChance(ServerLevel level, ServerPlayer player, Fires fires) {
        return chance(Config.discoveryChance(), calmDay(level), Config.dayDiscoveryMultiplier(),
            fires, homeMultiplier(player));
    }

    /** Players who have not pressed anything for a minute get no new vortices. */
    public static boolean afk(ServerPlayer player) {
        return afk(net.minecraft.Util.getMillis() - player.getLastActionTime());
    }

    /** Whether this much idle time counts as AFK. */
    public static boolean afk(long idleMillis) {
        return idleMillis > AFK_MILLIS;
    }

    /** Under a roof or in a cave: vortices neither appear for nor chase this player. */
    public static boolean enclosed(ServerPlayer player) {
        return player.level().getBrightness(net.minecraft.world.level.LightLayer.SKY,
            BlockPos.containing(player.getEyePosition())) <= ENCLOSED_SKY_LIGHT;
    }
}
