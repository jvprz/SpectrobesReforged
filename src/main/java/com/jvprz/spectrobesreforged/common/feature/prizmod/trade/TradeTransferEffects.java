package com.jvprz.spectrobesreforged.common.feature.prizmod.trade;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorEffects;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Cosmetic transfer only: records have already exchanged before an animation is scheduled. */
@EventBusSubscriber(modid=SpectrobesReforged.MODID)
public final class TradeTransferEffects {
    public static final int DURATION_TICKS=32;
    private static final Map<MinecraftServer,List<Transfer>> ACTIVE=new IdentityHashMap<>();
    private static final class Transfer {
        final ServerPlayer a,b;
        final ServerLevel level;
        int age=-6; // Let confirmation packets close both menus before the launch.
        Vec3 startA,startB;
        Transfer(ServerPlayer a,ServerPlayer b) {this.a=a;this.b=b;level=a.serverLevel();}
        boolean tick() {
            if(!a.isAlive() ||!b.isAlive() ||a.hasDisconnected() ||b.hasDisconnected()
                    ||a.serverLevel()!=level ||b.serverLevel()!=level ||a.distanceToSqr(b)>256)return false;
            if(age<0) {age++;return true;}
            var endA=chest(a);var endB=chest(b);
            if(age==0) {
                startA=endA;startB=endB;
                IncubatorEffects.transferLaunch(level,startA);
                IncubatorEffects.transferLaunch(level,startB);
            }
            // Reversed directions produce opposing spirals, keeping the two packets distinct.
            IncubatorEffects.transferPacket(level,IncubatorEffects.transferPosition(startA,endB,age,DURATION_TICKS));
            IncubatorEffects.transferPacket(level,IncubatorEffects.transferPosition(startB,endA,age,DURATION_TICKS));
            if(age++>=DURATION_TICKS) {
                IncubatorEffects.transferArrival(level,endA);
                IncubatorEffects.transferArrival(level,endB);
                var middle=endA.add(endB).scale(.5);
                level.playSound(null,BlockPos.containing(middle),ModSounds.AWAKENING_COMPLETE.get(),SoundSource.PLAYERS,.45F,1.1F);
                return false;
            }
            return true;
        }
    }
    private static Vec3 chest(ServerPlayer p) {return p.position().add(0,p.getBbHeight()*.65,0);}
    public static void start(ServerPlayer a,ServerPlayer b) {
        if(a==b ||a.serverLevel()!=b.serverLevel() ||a.distanceToSqr(b)>64)return;
        ACTIVE.computeIfAbsent(a.server,s->new ArrayList<>()).add(new Transfer(a,b));
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        var transfers=ACTIVE.get(event.getServer());if(transfers==null)return;
        transfers.removeIf(transfer->!transfer.tick());
        if(transfers.isEmpty())ACTIVE.remove(event.getServer());
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {ACTIVE.remove(event.getServer());}
}
