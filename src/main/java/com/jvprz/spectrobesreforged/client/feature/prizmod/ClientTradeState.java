package com.jvprz.spectrobesreforged.client.feature.prizmod;

import com.jvprz.spectrobesreforged.client.screen.PrizmodScreen;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodTrade;

public final class ClientTradeState {
    public static S2CPrizmodTrade state;
    public static long revision;
    public static void apply(S2CPrizmodTrade value) {
        state=value;revision++;
        if(value.phase()==4) {
            var mc=net.minecraft.client.Minecraft.getInstance();
            if(mc.player!=null) {
                if(mc.screen instanceof PrizmodScreen)mc.player.closeContainer();
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.spectrobesreforged.trade.complete"),true);
            }
        }
    }
    public static void clear() {state=null;revision++;}
}
