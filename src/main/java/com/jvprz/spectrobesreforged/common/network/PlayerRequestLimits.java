package com.jvprz.spectrobesreforged.common.network;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;

/**
 * Per-player request throttling for client-to-server packets.
 *
 * <p>Timestamps live only in memory: they are meaningless after a restart and must not end up in
 * player save files. Entries disappear with the {@link ServerPlayer} instance (logout or respawn).
 */
public final class PlayerRequestLimits {

    private static final String LEGACY_PREFIX = "SpectrobesRequest_";
    private static final Map<ServerPlayer, Map<String, Long>> LAST_REQUEST = new WeakHashMap<>();

    private PlayerRequestLimits() {}

    public static synchronized boolean allow(ServerPlayer player, String action, int ticks) {
        long now = player.serverLevel().getGameTime();
        // Older versions stored these timestamps in the player's persistent data; drop them when seen.
        player.getPersistentData().remove(LEGACY_PREFIX + action);

        Map<String, Long> actions = LAST_REQUEST.computeIfAbsent(player, ignored -> new HashMap<>());
        Long last = actions.get(action);
        if (last != null && now >= last && now - last < ticks) return false;
        actions.put(action, now);
        return true;
    }
}
