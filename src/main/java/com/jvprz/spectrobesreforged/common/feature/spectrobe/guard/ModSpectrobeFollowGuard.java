package com.jvprz.spectrobesreforged.common.feature.spectrobe.guard;

import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class ModSpectrobeFollowGuard {

    private ModSpectrobeFollowGuard() {}

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // cada 20 ticks (1 segundo) para no spamear
        if (player.tickCount % 20 != 0) return;

        // In a raid, or without a Prizmod, the child goes back into it; it returns on its own once allowed again.
        if (!SpectrobeManager.companionAllowed(player)) {
            var companion = SpectrobeManager.findActiveBaby(player.serverLevel(), player);
            if (companion != null) {
                // A mineral it was bringing over stays in the world instead of vanishing with it.
                if (companion.hasCarriedMineral()) companion.spawnAtLocation(companion.getMainHandItem().copy());
                companion.discard();
            }
            return;
        }

        PrizmodData data = player.getData(ModAttachments.PRIZMOD.get());
        SpectrobeEntry baby = data.getBabySlot().orElse(null);
        if (baby == null) return;

        // Si no hay bebé en ESTA dimensión cerca, lo recuperamos
        boolean hasBabyHere = SpectrobeManager.hasBabyNearby(player.serverLevel(), player);

        if (!hasBabyHere) {
            SpectrobeManager.recoverBaby(player, baby);
        }
    }
}
