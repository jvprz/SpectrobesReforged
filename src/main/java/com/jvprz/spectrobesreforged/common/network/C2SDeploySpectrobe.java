package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Sends out the selected team member, or calls it back if it is already out. */
public record C2SDeploySpectrobe(int slot, UUID expected) implements CustomPacketPayload {
    public static final Type<C2SDeploySpectrobe> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "deploy_spectrobe")
    );

    public static final StreamCodec<FriendlyByteBuf, C2SDeploySpectrobe> STREAM_CODEC = StreamCodec.of(
        (buf, v) -> {
            buf.writeVarInt(v.slot);
            buf.writeUUID(v.expected);
        },
        buf -> new C2SDeploySpectrobe(buf.readVarInt(), buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SDeploySpectrobe message, ServerPlayer player) {
        if (message.slot < 0 || message.slot >= 6 || !player.isAlive() || player.isSpectator()) return;
        if (!PlayerRequestLimits.allow(player, "team_deploy", 10)) return;
        TeamCombat.toggle(player, message.slot, message.expected);
    }
}
