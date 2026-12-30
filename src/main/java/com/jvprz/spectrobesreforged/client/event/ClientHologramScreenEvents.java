package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.screen.ExcavationScreen;
import com.jvprz.spectrobesreforged.client.screen.IncubatorScreen;
import com.jvprz.spectrobesreforged.client.screen.PrizmodScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** The hologram screens are see-through, so the HUD crosshair would show through them: hide it while one is open. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class ClientHologramScreenEvents {

    private ClientHologramScreenEvents() {}

    @SubscribeEvent
    public static void hideCrosshair(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR)) return;
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof ExcavationScreen || screen instanceof IncubatorScreen || screen instanceof PrizmodScreen)
            event.setCanceled(true);
    }
}
