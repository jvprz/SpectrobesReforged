package com.jvprz.spectrobesreforged.common.feature.scanner;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.network.S2CScanCooldown;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Personal, persistent recharge: swapping children or dimensions cannot restart the timer. */
@EventBusSubscriber(modid=SpectrobesReforged.MODID)
public final class ScanCooldown {
    private ScanCooldown() {}
    public static int remaining(ServerPlayer player) {
        long now=player.server.overworld().getGameTime();
        return (int)Math.clamp(PlayerState.of(player).scanReadyAt()-now,0,1200);
    }
    public static int duration(ServerPlayer player) { return Math.clamp(PlayerState.of(player).scanDuration(),0,1200); }
    public static boolean canScan(SpectrobeEntity mob) {
        return mob!=null &&!mob.isRangePaused() &&!mob.isLandingForScan() &&!mob.hasCarriedMineral() &&mob.getReaction()!=2;
    }
    public static boolean begin(ServerPlayer player) {
        if(remaining(player)>0)return false;
        int ticks=Config.scanCooldownTicks();
        if(ModEffects.has(player,PrismCube.KAPPA))ticks=ticks*3/4;
        PlayerState.of(player).setScan(player.server.overworld().getGameTime()+ticks,ticks);
        return true;
    }
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player,new S2CScanCooldown(remaining(player),duration(player)));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)sync(player);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)sync(player);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)sync(player);
    }
}
