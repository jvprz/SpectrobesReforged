package com.jvprz.spectrobesreforged.common.feature.cube;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Loaded prism cubes per level, for effects that belong to a place rather than a player: Alpha speeds up
 * incubators and Upsilon keeps vortices away. Server thread only.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class CubeAuras {

    private static final Map<ResourceKey<Level>, Map<PrismCube, Set<BlockPos>>> LOADED = new HashMap<>();

    private CubeAuras() {}

    public static void add(Level level, PrismCube cube, BlockPos pos) {
        LOADED.computeIfAbsent(level.dimension(), key -> new EnumMap<>(PrismCube.class))
            .computeIfAbsent(cube, key -> new HashSet<>()).add(pos.immutable());
    }

    public static void remove(Level level, PrismCube cube, BlockPos pos) {
        var cubes = LOADED.get(level.dimension());
        if (cubes != null && cubes.containsKey(cube)) cubes.get(cube).remove(pos);
    }

    /** Whether a loaded {@code cube} reaches {@code pos} (the same box a placed cube uses for players). */
    public static boolean near(Level level, BlockPos pos, PrismCube cube) {
        if (level == null || level.isClientSide) return false;
        var cubes = LOADED.get(level.dimension());
        var set = cubes == null ? null : cubes.get(cube);
        if (set == null) return false;
        for (var at : set)
            if (Math.abs(at.getX() - pos.getX()) <= PrismCube.RADIUS && Math.abs(at.getY() - pos.getY()) <= PrismCube.RADIUS &&
                Math.abs(at.getZ() - pos.getZ()) <= PrismCube.RADIUS) return true;
        return false;
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        LOADED.clear();
    }
}
