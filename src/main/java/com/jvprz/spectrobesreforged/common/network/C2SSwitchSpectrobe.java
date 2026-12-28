package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Quick switch key: sends out the next team member that can fight. */
public record C2SSwitchSpectrobe() implements CustomPacketPayload {
    public static final C2SSwitchSpectrobe INSTANCE = new C2SSwitchSpectrobe();
    public static final Type<C2SSwitchSpectrobe> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "switch_spectrobe")
    );
    public static final StreamCodec<FriendlyByteBuf, C2SSwitchSpectrobe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SSwitchSpectrobe message, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        // Shares the send-out key's limit, so alternating the two keys is no faster.
        if (!PlayerRequestLimits.allow(player, "team_deploy", 10)) return;
        TeamCombat.switchNext(player);
    }
}
