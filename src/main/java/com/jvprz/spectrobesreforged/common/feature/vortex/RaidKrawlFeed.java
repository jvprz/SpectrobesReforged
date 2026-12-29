package com.jvprz.spectrobesreforged.common.feature.vortex;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.network.S2CRaidKrawls;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Feeds one vortex raid's Krawl panels to the participants watching it (alive and within reach of the vortex).
 * Each player gets a packet only when what they see changes; leaving the raid sends an empty one.
 */
public final class RaidKrawlFeed {

    private final Map<UUID, S2CRaidKrawls> sent = new HashMap<>();

    public void update(ServerLevel level, VortexProgress progress, Set<ServerPlayer> watchers) {
        var payload = payload(level, progress);
        for (var id : Set.copyOf(sent.keySet())) {
            if (watchers.stream().anyMatch(player -> player.getUUID().equals(id))) continue;
            sent.remove(id);
            var player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) PacketDistributor.sendToPlayer(player, S2CRaidKrawls.NONE);
        }
        for (var player : watchers) {
            if (payload.equals(sent.get(player.getUUID()))) continue;
            sent.put(player.getUUID(), payload);
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Clears every watcher's raid HUD (the raid ended or the vortex is gone). */
    public void clear(ServerLevel level) {
        for (var id : sent.keySet()) {
            var player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) PacketDistributor.sendToPlayer(player, S2CRaidKrawls.NONE);
        }
        sent.clear();
    }

    private static S2CRaidKrawls payload(ServerLevel level, VortexProgress progress) {
        var krawls = new ArrayList<S2CRaidKrawls.Krawl>();
        var defeated = progress.defeated();
        int standing = 0;
        for (var id : progress.memberOrder()) {
            if (defeated.contains(id) || !(level.getEntity(id) instanceof KrawlEntity krawl) || !krawl.isAlive()) continue;
            standing++;
            if (krawls.size() >= S2CRaidKrawls.MAX) continue;
            krawls.add(
                new S2CRaidKrawls.Krawl(
                    id,
                    krawl.getKrawlKey(),
                    krawl.element().toLowerCase(Locale.ROOT),
                    krawl.isLeader(),
                    // Half points are enough for the bar and keep tiny changes from resending.
                    Math.round(krawl.getHealth() * 2) / 2F,
                    Math.round(krawl.getMaxHealth() * 2) / 2F
                )
            );
        }
        return new S2CRaidKrawls(progress.playerCount(), standing, java.util.List.copyOf(krawls));
    }
}
