package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Per-player request throttling for client-to-server packets.
 *
 * <p>Timestamps live only in memory: they are meaningless after a restart and must not end up in
 * player save files. Entries disappear with the {@link ServerPlayer} instance (logout or respawn).
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class PlayerRequestLimits {

    private static final String LEGACY_PREFIX = "SpectrobesRequest_";
    private static final String LEGACY_FEED = "PrizmodFeedTick";
    private static final Map<ServerPlayer, Map<String, Long>> LAST_REQUEST = new WeakHashMap<>();

    private PlayerRequestLimits() {}

    public static synchronized boolean allow(ServerPlayer player, String action, int ticks) {
        // Server ticks, unlike the level's game time, keep counting while /tick freeze is on.
        long now = player.server.getTickCount();
        Map<String, Long> actions = LAST_REQUEST.computeIfAbsent(player, ignored -> new HashMap<>());
        Long last = actions.get(action);
        if (last != null && now >= last && now - last < ticks) return false;
        actions.put(action, now);
        return true;
    }

    /** A living player who is not spectating, within this action's rate limit (only counted if the rest holds). */
    public static boolean allowActive(ServerPlayer player, String action, int ticks) {
        return player.isAlive() && !player.isSpectator() && allow(player, action, ticks);
    }

    /** Older versions stored these timestamps in the player's persistent data; drop them once per login. */
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        var data = event.getEntity().getPersistentData();
        for (String key : List.copyOf(data.getAllKeys()))
            if (key.startsWith(LEGACY_PREFIX) || key.equals(LEGACY_FEED)) data.remove(key);
    }
}
