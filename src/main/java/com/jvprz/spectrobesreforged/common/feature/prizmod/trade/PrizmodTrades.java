package com.jvprz.spectrobesreforged.common.feature.prizmod.trade;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.feature.prizmod.*;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.feature.progression.MultiplayerProgression;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.network.*;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid=SpectrobesReforged.MODID)
public final class PrizmodTrades {
    private static final Map<MinecraftServer,Map<UUID,Session>> SERVERS=new IdentityHashMap<>();
    private static final class Session {
        final UUID id=UUID.randomUUID();final ServerPlayer a,b;final TradeOffers offers=new TradeOffers();
        boolean active;long until;
        Session(ServerPlayer a,ServerPlayer b) {this.a=a;this.b=b;until=clock(a)+600;}
        ServerPlayer other(ServerPlayer p) {return p==a?b:a;}
        int side(ServerPlayer p) {return p==a?0:1;}
    }
    private static long clock(ServerPlayer p) {return p.server.overworld().getGameTime();}
    private static Map<UUID,Session> sessions(ServerPlayer p) {return SERVERS.computeIfAbsent(p.server,s->new HashMap<>());}
    public static boolean isTrading(ServerPlayer p) {var s=sessions(p).get(p.getUUID());return s!=null &&s.active;}
    private static boolean eligible(ServerPlayer p) {
        return p.isAlive() &&!p.isSpectator() &&!p.hasDisconnected() &&PrizmodAccess.canUse(p) &&!VortexEncounters.inActiveRaid(p);
    }
    private static boolean nearby(ServerPlayer a,ServerPlayer b) {
        double reach=ModEffects.has(a,PrismCube.SIGMA)||ModEffects.has(b,PrismCube.SIGMA)?16:8;
        return a!=b &&a.level()==b.level() &&a.distanceToSqr(b)<=reach*reach;
    }
    private static boolean valid(Session s) {
        return eligible(s.a) &&eligible(s.b) &&nearby(s.a,s.b) &&clock(s.a)<s.until
            &&s.a.containerMenu instanceof PrizmodMenu
            &&(!s.active ||s.a.containerMenu instanceof PrizmodMenu &&s.b.containerMenu instanceof PrizmodMenu);
    }
    public static void handle(ServerPlayer player,C2SPrizmodTrade p) {
        if(!(player.containerMenu instanceof PrizmodMenu) ||!eligible(player))return;
        var map=sessions(player);var s=map.get(player.getUUID());
        if(s!=null &&!valid(s)) {finish(s,false);s=null;}
        if(p.action()==C2SPrizmodTrade.LIST) {
            if(s!=null)send(s,player);else list(player,"");return;
        }
        if(p.action()==C2SPrizmodTrade.INVITE &&s==null) {
            var target=player.server.getPlayerList().getPlayer(p.target());
            if(invite(player,target).isEmpty())list(player,"unavailable");
            return;
        }
        if(s==null ||!s.id.equals(p.session()))return;
        if(p.action()==C2SPrizmodTrade.CANCEL) {finish(s,false);return;}
        if(p.action()==C2SPrizmodTrade.ACCEPT &&player==s.b &&!s.active
                &&s.a.containerMenu instanceof PrizmodMenu) {
            s.active=true;s.until=clock(player)+2400;sendBoth(s);return;
        }
        if(!s.active)return;
        int side=s.side(player);
        if(p.action()==C2SPrizmodTrade.OFFER) {
            var entry=player.getData(ModAttachments.PRIZMOD.get()).findInBox(p.specimen()).orElse(null);
            if(entry==null)return;
            // Favorites stay home: the player must take the star off first.
            if(player.getData(ModAttachments.PRIZMOD.get()).isFavorite(entry.id())) {
                player.displayClientMessage(Component.translatable("gui.spectrobesreforged.trade.favorite_locked"),true);
                return;
            }
            s.offers.offer(side,entry);
        } else if(p.action()==C2SPrizmodTrade.READY) s.offers.ready(side,p.revision());
        else if(p.action()==C2SPrizmodTrade.CONFIRM &&s.offers.confirm(side,p.revision())) {
            boolean exchanged=valid(s) &&TradeOffers.exchange(s.a.getData(ModAttachments.PRIZMOD.get()),
                    s.b.getData(ModAttachments.PRIZMOD.get()),s.offers.offer(0),s.offers.offer(1));
            if(exchanged)log(s);
            finish(s,exchanged);return;
        }
        s.until=clock(player)+2400;sendBoth(s);
    }
    public static Optional<UUID> invite(ServerPlayer player,ServerPlayer target) {
        var map=sessions(player);
        if(target==null ||!(player.containerMenu instanceof PrizmodMenu) ||!eligible(player) ||!eligible(target)
                ||!nearby(player,target) ||map.containsKey(player.getUUID()) ||map.containsKey(target.getUUID()))return Optional.empty();
        var s=new Session(player,target);map.put(player.getUUID(),s);map.put(target.getUUID(),s);
        // Invite/cancel loops must not flood the target's chat: announce each pair at most every 5 seconds.
        if(PlayerRequestLimits.allow(player,"trade_invite_"+target.getUUID(),100))
            target.displayClientMessage(Component.translatable("gui.spectrobesreforged.trade.invitation",player.getGameProfile().getName()),false);
        sendBoth(s);return Optional.of(s.id);
    }
    private static void sendBoth(Session s) {send(s,s.a);send(s,s.b);}
    private static void send(Session s,ServerPlayer p) {
        int side=s.side(p);var own=s.offers.offer(side);var other=s.offers.offer(1-side);
        PacketDistributor.sendToPlayer(p,new S2CPrizmodTrade(s.active?3:(p==s.a?1:2),s.id,s.offers.revision(),
                s.other(p).getGameProfile().getName(),List.of(),own==null?null:PrizmodSync.toSnapshotEntry(own),
                other==null?null:PrizmodSync.toSnapshotEntry(other),s.offers.ready(side),s.offers.ready(1-side),
                s.offers.confirmed(side),s.offers.confirmed(1-side),""));
    }
    private static void list(ServerPlayer p,String message) {
        var peers=p.serverLevel().players().stream().filter(q->eligible(q) &&nearby(p,q) &&!sessions(p).containsKey(q.getUUID()))
                .sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(16)
                .map(q->new S2CPrizmodTrade.Peer(q.getUUID(),q.getGameProfile().getName())).toList();
        PacketDistributor.sendToPlayer(p,new S2CPrizmodTrade(0,C2SPrizmodTrade.NONE,0,"",peers,null,null,false,false,false,false,message));
    }
    private static void finish(Session s,boolean success) {
        var map=sessions(s.a);map.remove(s.a.getUUID());map.remove(s.b.getUUID());
        if(success)TradeTransferEffects.start(s.a,s.b);
        for(var p:List.of(s.a,s.b))if(!p.hasDisconnected()) {
            if(success) {
                PrizmodSync.sync(p);
                MultiplayerProgression.action(p,"trade");
            }
            PacketDistributor.sendToPlayer(p,new S2CPrizmodTrade(success?4:5,s.id,s.offers.revision(),
                    s.other(p).getGameProfile().getName(),List.of(),null,null,false,false,false,false,success?"complete":"cancelled"));
        }
    }
    /** One server log line per completed trade, so admins can trace where a Spectrobe went. */
    private static void log(Session s) {
        if(!Config.logTrades())return;
        SpectrobesReforged.LOGGER.info("[Trade] {} ({}) gave {}; {} ({}) gave {}",
                s.a.getGameProfile().getName(),s.a.getUUID(),describe(s.offers.offer(0)),
                s.b.getGameProfile().getName(),s.b.getUUID(),describe(s.offers.offer(1)));
    }
    private static String describe(SpectrobeEntry e) {
        return e==null?"nothing":e.species()+" Lv"+e.level()+" ["+e.id()+"]";
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        var map=SERVERS.get(event.getServer());if(map==null)return;
        for(var s:new HashSet<>(map.values())) {
            if(!valid(s)) {finish(s,false);continue;}
            if(s.active)for(int side=0;side<2;side++) {
                var p=side==0?s.a:s.b;var offer=s.offers.offer(side);
                if(offer!=null &&!p.getData(ModAttachments.PRIZMOD.get()).findInBox(offer.id()).filter(offer::equals).isPresent()) {
                    s.offers.offer(side,null);sendBoth(s);
                }
            }
        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {SERVERS.remove(event.getServer());}
}
