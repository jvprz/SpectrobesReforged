package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The R key in combat: the deployed Spectrobe uses its ability. {@code press} is kept for wire compatibility. */
public record C2SSpectrobeCommand(boolean press) implements CustomPacketPayload {
    public static final Type<C2SSpectrobeCommand> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "spectrobe_command")
    );

    public static final StreamCodec<FriendlyByteBuf, C2SSpectrobeCommand> STREAM_CODEC = StreamCodec.of(
        (buf, v) -> buf.writeBoolean(v.press),
        buf -> new C2SSpectrobeCommand(buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SSpectrobeCommand message, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (!message.press || !PlayerRequestLimits.allow(player, "spectrobe_command", 4)) return;
        TeamCombat.command(player);
    }
}
