package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.input.ModKeybinds;
import com.jvprz.spectrobesreforged.client.feature.team.ClientTeamSelection;
import com.jvprz.spectrobesreforged.common.network.C2SDeploySpectrobe;
import com.jvprz.spectrobesreforged.common.network.C2STriggerSpectrobeRangeScan;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class ClientInputEvents {

    private ClientInputEvents() {}

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Refreshes the cached combat state before the scan key reads it.
        com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.tick();
        while (ModKeybinds.RANGE_SCAN.consumeClick()) {
            if (mc.screen != null) continue;
            // In combat the scan key uses the ability of the team member that is out; otherwise it scans.
            if (com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.ready()) com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.use();
            else if (com.jvprz.spectrobesreforged.client.feature.scanner.ClientScanCooldown.remaining()==0) PacketDistributor.sendToServer(new C2STriggerSpectrobeRangeScan());
        }
        while (ModKeybinds.OPEN_PRIZMOD.consumeClick()) {
            if (mc.screen != null) continue;
            if (com.jvprz.spectrobesreforged.common.compat.OptionalEquipment.hasCurios()) {
                com.jvprz.spectrobesreforged.client.compat.CuriosKeys.consumeSharedShortcut(ModKeybinds.OPEN_PRIZMOD);
            }
            PacketDistributor.sendToServer(new com.jvprz.spectrobesreforged.common.network.C2SOpenPrizmod());
        }
        while (ModKeybinds.TEAM_PREVIOUS.consumeClick()) if (mc.screen == null) ClientTeamSelection.move(-1);
        while (ModKeybinds.TEAM_NEXT.consumeClick()) if (mc.screen == null) ClientTeamSelection.move(1);
        while (ModKeybinds.TEAM_DEPLOY.consumeClick()) {
            var entry = ClientTeamSelection.entry();
            if (mc.screen == null && entry != null)
                PacketDistributor.sendToServer(new C2SDeploySpectrobe(ClientTeamSelection.selected(), entry.id()));
        }
        // Up sends out the selected member and down calls back the one that is out; both use V's toggle request.
        while (ModKeybinds.TEAM_SEND_OUT.consumeClick()) {
            var entry = ClientTeamSelection.entry();
            if (mc.screen == null && entry != null && !com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.isOut(entry.id()))
                PacketDistributor.sendToServer(new C2SDeploySpectrobe(ClientTeamSelection.selected(), entry.id()));
        }
        while (ModKeybinds.TEAM_RECALL.consumeClick()) {
            if (mc.screen != null) continue;
            var team = com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState.TEAM;
            for (int i = 0; i < team.size(); i++) {
                var entry = team.get(i);
                if (entry != null && com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.isOut(entry.id())) {
                    PacketDistributor.sendToServer(new C2SDeploySpectrobe(i, entry.id()));
                    break;
                }
            }
        }
    }
}
