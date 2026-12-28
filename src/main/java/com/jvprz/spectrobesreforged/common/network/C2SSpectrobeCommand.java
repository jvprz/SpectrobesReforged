package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The R key in combat: the deployed Spectrobe uses its ability. */
public record C2SSpectrobeCommand() implements CustomPacketPayload {
    public static final C2SSpectrobeCommand INSTANCE = new C2SSpectrobeCommand();
    public static final Type<C2SSpectrobeCommand> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "spectrobe_command")
    );

    public static final StreamCodec<FriendlyByteBuf, C2SSpectrobeCommand> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SSpectrobeCommand message, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (!PlayerRequestLimits.allow(player, "spectrobe_command", 4)) return;
        TeamCombat.command(player);
    }
}
