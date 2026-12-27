package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeEvolution;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Evolves a Child from the open Prizmod; the server checks every requirement again. */
public record C2SEvolveSpectrobe(UUID id) implements CustomPacketPayload {
    public static final Type<C2SEvolveSpectrobe> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "evolve_spectrobe")
    );

    public static final StreamCodec<FriendlyByteBuf, C2SEvolveSpectrobe> STREAM_CODEC = StreamCodec.of(
        (buf, v) -> buf.writeUUID(v.id),
        buf -> new C2SEvolveSpectrobe(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SEvolveSpectrobe message, ServerPlayer player) {
        if (com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades.isTrading(player)) return;
        if (!(player.containerMenu instanceof PrizmodMenu menu) || !menu.stillValid(player)) return;
        if (!PlayerRequestLimits.allow(player, "prizmod_evolve", 10)) return;
        if (SpectrobeEvolution.evolve(player, message.id) != SpectrobeEvolution.Result.EVOLVED)
            ModSnapshotSender.sendSnapshot(player, player.getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.PRIZMOD.get()));
    }
}
