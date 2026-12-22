package com.jvprz.spectrobesreforged.common.feature.progression;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
@EventBusSubscriber(modid=SpectrobesReforged.MODID)
public final class MultiplayerProgression {
    public static final String ROOT="multiplayer";
    public static void refresh(MinecraftServer server) {
        var players=server.getPlayerList().getPlayers().stream().filter(p->!(p instanceof FakePlayer) &&!p.hasDisconnected()).toList();
        if(!MultiplayerDiscovery.get(server).observe(players.size()))return;
        for(var player:players)ModProgression.award(player,ROOT);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)refresh(player.server);
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        if(event.getServer().getTickCount()%20==0 &&event.getServer().getPlayerList().getPlayerCount()>0)refresh(event.getServer());
    }
    private static boolean eligible(ServerPlayer player) {
        if(player instanceof FakePlayer)return false;
        var root=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID,ROOT));
        return root!=null &&player.getAdvancements().getOrStartProgress(root).isDone();
    }
    public static void action(ServerPlayer player,String action) {
        if(!eligible(player))return;
        ModProgression.award(player,"multiplayer_"+action);
        if(Set.of("excavation","trade","vortex").contains(action)) {
            var all=player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID,"multiplayer_expedition"));
            if(all!=null)player.getAdvancements().award(all,action);
        }
    }
    public static void excavation(Collection<ServerPlayer> workers,boolean perfect) {
        var eligible=workers.stream().filter(p->p.isAlive() &&!p.isSpectator() &&!(p instanceof FakePlayer))
                .collect(java.util.stream.Collectors.toMap(ServerPlayer::getUUID,p->p,(a,b)->a));
        if(eligible.size()<2)return;
        for(var player:eligible.values()) {
            action(player,"excavation");if(perfect)action(player,"perfect");
        }
    }
}
