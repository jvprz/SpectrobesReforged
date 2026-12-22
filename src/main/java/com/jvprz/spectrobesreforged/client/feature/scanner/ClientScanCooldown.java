package com.jvprz.spectrobesreforged.client.feature.scanner;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Server-confirmed timer; ticking follows gameplay and pauses with single-player. */
@EventBusSubscriber(modid=SpectrobesReforged.MODID,value=Dist.CLIENT)
public final class ClientScanCooldown {
    private static int remaining,duration;
    private ClientScanCooldown() {}
    public static void apply(int ticks,int total) { remaining=ticks;duration=total; }
    public static void clear() { remaining=duration=0; }
    public static int remaining() { return remaining; }
    public static float ready(float partial) {
        return duration<=0?1:1-Math.clamp((remaining-partial)/duration,0,1);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null) { clear();return; }
        if(!mc.isPaused() &&remaining>0)remaining--;
    }
}
