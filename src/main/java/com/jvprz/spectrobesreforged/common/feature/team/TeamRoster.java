package com.jvprz.spectrobesreforged.common.feature.team;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexProgress;
import com.jvprz.spectrobesreforged.common.network.S2CRaidAllies;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Shares the fighters of the other players in the same vortex raid, about once a second and only when
 * something changed. Players outside a raid get one empty list so their HUD clears.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class TeamRoster {

    private static final int INTERVAL = 20;
    /** Last list sent to each player; no entry means the client shows nothing. */
    private static final Map<UUID, List<S2CRaidAllies.Ally>> SENT = new HashMap<>();

    private TeamRoster() {}

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % INTERVAL != 0) return;
        var raids = raids(server);
        for (var player : server.getPlayerList().getPlayers()) {
            var raid = raids.get(player.getUUID());
            var allies = raid == null ? List.<S2CRaidAllies.Ally>of() : allies(server, player, raid);
            if (allies.equals(SENT.getOrDefault(player.getUUID(), List.of()))) continue;
            if (allies.isEmpty()) SENT.remove(player.getUUID());
            else SENT.put(player.getUUID(), allies);
            PacketDistributor.sendToPlayer(player, new S2CRaidAllies(allies));
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    /** The client clears its list on respawn and dimension travel, so the next update is sent again. */
    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    /** Active raid of every player in one, straight from the raid ledgers. */
    private static Map<UUID, VortexProgress> raids(MinecraftServer server) {
        var raids = new HashMap<UUID, VortexProgress>();
        for (var raid : VortexEncounters.activeRaids(server))
            for (var participant : raid.progress().participants()) raids.put(participant.id(), raid.progress());
        return raids;
    }

    private static List<S2CRaidAllies.Ally> allies(MinecraftServer server, ServerPlayer viewer, VortexProgress raid) {
        var allies = new ArrayList<S2CRaidAllies.Ally>();
        for (var participant : raid.participants()) {
            if (allies.size() >= S2CRaidAllies.MAX) break;
            if (participant.id().equals(viewer.getUUID())) continue;
            var ally = server.getPlayerList().getPlayer(participant.id());
            var fighter = ally == null ? null : fighter(ally);
            if (fighter == null) continue;
            allies.add(
                new S2CRaidAllies.Ally(
                    ally.getGameProfile().getName(),
                    fighter.getSpeciesKey(),
                    fighter.getTextureVariant(),
                    // Half points are enough for a bar and avoid resending for tiny changes.
                    Math.round(fighter.getHealth() * 2) / 2F,
                    Math.round(fighter.getMaxHealth() * 2) / 2F
                )
            );
        }
        return List.copyOf(allies);
    }

    /** The team member the player has out, if it is alive. */
    private static SpectrobeEntity fighter(ServerPlayer player) {
        UUID id = PlayerState.of(player).deployedFighter();
        if (id == null) return null;
        return player.serverLevel().getEntity(id) instanceof SpectrobeEntity fighter && fighter.isAlive()
            ? fighter
            : null;
    }
}
