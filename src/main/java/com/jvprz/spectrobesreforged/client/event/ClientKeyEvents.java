package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.input.ModKeybinds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class ClientKeyEvents {

    private ClientKeyEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ModKeybinds.RANGE_SCAN);
        event.register(ModKeybinds.OPEN_PRIZMOD);
        event.register(ModKeybinds.TEAM_PREVIOUS);
        event.register(ModKeybinds.TEAM_NEXT);
        event.register(ModKeybinds.TEAM_DEPLOY);
        event.register(ModKeybinds.TEAM_SEND_OUT);
        event.register(ModKeybinds.TEAM_RECALL);
    }
}
