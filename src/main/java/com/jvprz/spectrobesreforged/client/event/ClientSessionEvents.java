package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientTradeState;
import com.jvprz.spectrobesreforged.client.feature.scanner.ClientScanCooldown;
import com.jvprz.spectrobesreforged.client.feature.team.ClientRaidAllies;
import com.jvprz.spectrobesreforged.client.feature.team.ClientRaidKrawls;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.List;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class ClientSessionEvents {

    private ClientSessionEvents() {}

    // Local welcome with the current version and chapter. Login fires once per connection, not on respawn or
    // dimension travel.
    @SubscribeEvent
    public static void login(ClientPlayerNetworkEvent.LoggingIn event) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        String version = net.neoforged.fml.ModList.get()
            .getModContainerById(SpectrobesReforged.MODID)
            .map(container -> container.getModInfo().getVersion().toString())
            .orElse("?");
        mc.gui.getChat().addMessage(
            net.minecraft.network.chat.Component.literal("[Spectrobes Reforged] ")
                .withStyle(net.minecraft.ChatFormatting.AQUA)
                .append(
                    net.minecraft.network.chat.Component.translatable("spectrobesreforged.ui.welcome", version).withStyle(
                        net.minecraft.ChatFormatting.GRAY
                    )
                )
                .append(" ")
                .append(
                    net.minecraft.network.chat.Component.translatable("spectrobesreforged.ui.discord").withStyle(
                        style ->
                            style
                                .withColor(net.minecraft.ChatFormatting.AQUA)
                                .withUnderlined(true)
                                .withClickEvent(
                                    new net.minecraft.network.chat.ClickEvent(
                                        net.minecraft.network.chat.ClickEvent.Action.OPEN_URL,
                                        "https://discord.gg/zCSxWk4CtJ"
                                    )
                                )
                    )
                )
        );
    }

    /** Respawn and dimension travel: the server sends the raid allies again if they still apply. */
    @SubscribeEvent
    public static void clone(ClientPlayerNetworkEvent.Clone event) {
        ClientRaidAllies.clear();
        ClientRaidKrawls.clear();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientTradeState.clear();
        ClientScanCooldown.clear();
        ClientRaidAllies.clear();
        ClientRaidKrawls.clear();
        SyncedGameData.clear();
        ClientPrizmodState.setSnapshot(List.of(), List.of(), null);
        ClientPrizmodState.setIndex(java.util.Map.of());
    }
}
