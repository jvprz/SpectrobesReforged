package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record C2SExcavationCursor(int container, int x, int y, int tool, boolean using) implements CustomPacketPayload {
    public static final Type<C2SExcavationCursor> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "excavation_cursor")
    );
    public static final StreamCodec<FriendlyByteBuf, C2SExcavationCursor> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, C2SExcavationCursor::container,
        ByteBufCodecs.VAR_INT, C2SExcavationCursor::x,
        ByteBufCodecs.VAR_INT, C2SExcavationCursor::y,
        ByteBufCodecs.VAR_INT, C2SExcavationCursor::tool,
        ByteBufCodecs.BOOL, C2SExcavationCursor::using,
        C2SExcavationCursor::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SExcavationCursor packet, ServerPlayer player) {
        if (!PlayerRequestLimits.allowActive(player, "excavation_cursor", 1)) return;
        var table = ExcavationMenu.tableOf(player, packet.container);
        if (table != null) table.cursor(player, packet.x, packet.y, packet.tool, packet.using);
    }
}
