package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeEvolution;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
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

    public static final StreamCodec<FriendlyByteBuf, C2SEvolveSpectrobe> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, C2SEvolveSpectrobe::id,
        C2SEvolveSpectrobe::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SEvolveSpectrobe message, ServerPlayer player) {
        if (!PrizmodMenu.inUse(player)) return;
        if (!PlayerRequestLimits.allow(player, "prizmod_evolve", 10)) return;
        if (SpectrobeEvolution.evolve(player, message.id) != SpectrobeEvolution.Result.EVOLVED)
            PrizmodSync.sync(player, player.getData(ModAttachments.PRIZMOD.get()));
    }
}
