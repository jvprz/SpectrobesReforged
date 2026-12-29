package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers every payload of the mod.
 *
 * <p>NeoForge runs payload handlers on the main thread by default. Serverbound handlers only
 * accept packets from a {@link ServerPlayer} and validate everything themselves. Clientbound
 * handlers are queued with {@code enqueueWork} so they run between client ticks.
 *
 * <p>Clientbound handlers must stay lambdas (not method references): the lambda body is only
 * linked when a packet arrives, so client-only classes are never loaded on a dedicated server.
 */
public final class ModNetwork {

    /** Bump whenever any payload's wire format changes. */
    private static final String PROTOCOL_VERSION = "29";

    private ModNetwork() {}

    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(SpectrobesReforged.MODID).versioned(PROTOCOL_VERSION);

        // Server -> client
        toClient(registrar, S2CExcavationCoop.TYPE, S2CExcavationCoop.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.event.ClientPayloadHandlers.excavation(packet)
        );
        toClient(registrar, S2CExcavationBoard.TYPE, S2CExcavationBoard.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.event.ClientPayloadHandlers.excavationBoard(packet)
        );
        toClient(registrar, S2CGameData.TYPE, S2CGameData.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.event.ClientPayloadHandlers.definitions(packet)
        );
        toClient(registrar, S2CPrizmodSnapshot.TYPE, S2CPrizmodSnapshot.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.event.ClientPayloadHandlers.prizmod(packet)
        );
        toClient(registrar, S2CPrizmodIndex.TYPE, S2CPrizmodIndex.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState.setIndex(packet.discovered())
        );
        toClient(registrar, S2CPrizmodDelta.TYPE, S2CPrizmodDelta.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.event.ClientPayloadHandlers.prizmodDelta(packet)
        );

        toClient(registrar, S2CCubeBonuses.TYPE, S2CCubeBonuses.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.common.feature.cube.CubeBonuses.applyClient(packet.mask()));
        toClient(registrar, S2CTeamOut.TYPE, S2CTeamOut.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.applyOut(packet.out().orElse(null)));
        toClient(registrar, S2CRaidAllies.TYPE, S2CRaidAllies.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.feature.team.ClientRaidAllies.apply(packet.allies()));
        toClient(registrar, S2CRaidKrawls.TYPE, S2CRaidKrawls.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.feature.team.ClientRaidKrawls.apply(packet));
        toClient(registrar, S2CAbilityCooldown.TYPE, S2CAbilityCooldown.STREAM_CODEC, packet ->
            com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.applyCooldown(packet.remaining()));
        toClient(registrar,S2CScanCooldown.TYPE,S2CScanCooldown.STREAM_CODEC,packet->
                com.jvprz.spectrobesreforged.client.feature.scanner.ClientScanCooldown.apply(packet.remaining(),packet.duration()));

        toClient(registrar,S2CPrizmodTrade.TYPE,S2CPrizmodTrade.STREAM_CODEC,packet->
            com.jvprz.spectrobesreforged.client.feature.prizmod.ClientTradeState.apply(packet));
        toServer(registrar,C2SPrizmodTrade.TYPE,C2SPrizmodTrade.STREAM_CODEC,C2SPrizmodTrade::handle);
        // Client -> server
        toServer(registrar, C2SExcavationCursor.TYPE, C2SExcavationCursor.STREAM_CODEC, C2SExcavationCursor::handle);
        toServer(registrar, C2SOpenPrizmod.TYPE, C2SOpenPrizmod.STREAM_CODEC, C2SOpenPrizmod::handle);
        toServer(registrar, C2SExcavate.TYPE, C2SExcavate.STREAM_CODEC, C2SExcavate::handle);
        toServer(registrar, C2SFeedSpectrobe.TYPE, C2SFeedSpectrobe.STREAM_CODEC, C2SFeedSpectrobe::handle);
        toServer(registrar, C2SUseSerum.TYPE, C2SUseSerum.STREAM_CODEC, C2SUseSerum::handle);
        toServer(registrar, C2SOrganizePrizmod.TYPE, C2SOrganizePrizmod.STREAM_CODEC, C2SOrganizePrizmod::handle);
        toServer(registrar, C2SMoveSpectrobe.TYPE, C2SMoveSpectrobe.STREAM_CODEC, C2SMoveSpectrobe::handle);
        toServer(registrar, C2SDeploySpectrobe.TYPE, C2SDeploySpectrobe.STREAM_CODEC, C2SDeploySpectrobe::handle);
        toServer(registrar, C2SSwitchSpectrobe.TYPE, C2SSwitchSpectrobe.STREAM_CODEC, C2SSwitchSpectrobe::handle);
        toServer(registrar, C2SEvolveSpectrobe.TYPE, C2SEvolveSpectrobe.STREAM_CODEC, C2SEvolveSpectrobe::handle);
        toServer(registrar, C2SSpectrobeCommand.TYPE, C2SSpectrobeCommand.STREAM_CODEC, C2SSpectrobeCommand::handle);
        toServer(
            registrar,
            C2STriggerSpectrobeRangeScan.TYPE,
            C2STriggerSpectrobeRangeScan.STREAM_CODEC,
            C2STriggerSpectrobeRangeScan::handle
        );
    }

    private static <T extends CustomPacketPayload> void toClient(
        PayloadRegistrar registrar,
        CustomPacketPayload.Type<T> type,
        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
        Consumer<T> handler
    ) {
        registrar.playToClient(type, codec, (packet, context) -> context.enqueueWork(() -> handler.accept(packet)));
    }

    private static <T extends CustomPacketPayload> void toServer(
        PayloadRegistrar registrar,
        CustomPacketPayload.Type<T> type,
        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
        BiConsumer<T, ServerPlayer> handler
    ) {
        registrar.playToServer(type, codec, (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                handler.accept(packet, player);
            }
        });
    }
}
