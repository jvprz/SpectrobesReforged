package com.jvprz.spectrobesreforged.common.feature.spectrobe.guard;

import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;

public final class ModSpectrobePortalGuard {

    private ModSpectrobePortalGuard() {}

    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent event) {
        Entity e = event.getEntity();

        // Si es tu bebé Prizmod, no puede cruzar dimensiones
        if (e instanceof SpectrobeEntity spectrobe) {
            if (spectrobe.isPrizmodBaby()) {
                event.setCanceled(true);
            }
        }
    }
}
