package com.jvprz.spectrobesreforged.common.worldgen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Remembers where world generation tried to build a fossil site and whether it fit, so the locate command can
 * tell a confirmed site from a predicted one. Generation runs on worker threads, so attempts are queued and
 * folded into the saved data on the server thread.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class FossilSiteLedger extends SavedData {

    private static final String NAME = "spectrobesreforged_fossil_sites";
    private static final Factory<FossilSiteLedger> FACTORY = new Factory<>(FossilSiteLedger::new, FossilSiteLedger::load, null);
    private static final Map<ResourceKey<Level>, Queue<Attempt>> PENDING = new ConcurrentHashMap<>();

    private record Attempt(FossilSiteLocator.Kind kind, long column, boolean placed) {}

    private final Map<FossilSiteLocator.Kind, Long2ByteOpenHashMap> outcomes = new java.util.EnumMap<>(FossilSiteLocator.Kind.class);

    private FossilSiteLedger() {
        for (var kind : FossilSiteLocator.Kind.values()) outcomes.put(kind, new Long2ByteOpenHashMap());
    }

    /** Called by the site features with the origin they were given, whether or not the site fit there. */
    static void record(WorldGenLevel level, FossilSiteLocator.Kind kind, BlockPos origin, boolean placed) {
        PENDING.computeIfAbsent(level.getLevel().dimension(), key -> new ConcurrentLinkedQueue<>())
            .add(new Attempt(kind, ChunkPos.asLong(origin.getX(), origin.getZ()), placed));
    }

    public static FossilSiteLedger get(ServerLevel level) {
        var ledger = level.getDataStorage().computeIfAbsent(FACTORY, NAME);
        var queue = PENDING.get(level.dimension());
        if (queue != null) {
            boolean changed = false;
            for (Attempt attempt; (attempt = queue.poll()) != null; changed = true)
                ledger.outcomes.get(attempt.kind()).put(attempt.column(), (byte) (attempt.placed() ? 1 : 0));
            if (changed) ledger.setDirty();
        }
        return ledger;
    }

    @SubscribeEvent
    public static void drain(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var queue = PENDING.get(level.dimension());
        if (queue != null && !queue.isEmpty()) get(level);
    }

    /** Attempts left over from one world must not leak into the next one opened in the same session. */
    @SubscribeEvent
    public static void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        PENDING.clear();
    }

    /** {@code TRUE} if the site was built at this column, {@code FALSE} if it did not fit, {@code null} if unknown. */
    Boolean outcome(FossilSiteLocator.Kind kind, int x, int z) {
        var map = outcomes.get(kind);
        long key = ChunkPos.asLong(x, z);
        return map.containsKey(key) ? map.get(key) == 1 : null;
    }

    private static FossilSiteLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        var ledger = new FossilSiteLedger();
        for (var kind : FossilSiteLocator.Kind.values()) {
            var map = ledger.outcomes.get(kind);
            for (long column : tag.getLongArray(kind.key + "_placed")) map.put(column, (byte) 1);
            for (long column : tag.getLongArray(kind.key + "_failed")) map.put(column, (byte) 0);
        }
        return ledger;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        for (var kind : FossilSiteLocator.Kind.values()) {
            var placed = new it.unimi.dsi.fastutil.longs.LongArrayList();
            var failed = new it.unimi.dsi.fastutil.longs.LongArrayList();
            outcomes.get(kind).long2ByteEntrySet().forEach(e -> (e.getByteValue() == 1 ? placed : failed).add(e.getLongKey()));
            tag.putLongArray(kind.key + "_placed", placed.toLongArray());
            tag.putLongArray(kind.key + "_failed", failed.toLongArray());
        }
        return tag;
    }
}
