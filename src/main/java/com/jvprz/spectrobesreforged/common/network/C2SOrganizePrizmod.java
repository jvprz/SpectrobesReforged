package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record C2SOrganizePrizmod(
    Action action,
    int index,
    int destination,
    String label,
    List<UUID> entries,
    UUID expectedTarget
) implements CustomPacketPayload {
    public enum Action {
        CREATE,
        RENAME,
        DELETE,
        REORDER,
        FAVORITE,
        MOVE,
    }

    public static final Type<C2SOrganizePrizmod> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "organize_prizmod")
    );
    public static final StreamCodec<FriendlyByteBuf, C2SOrganizePrizmod> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> {
            buf.writeEnum(value.action);
            buf.writeVarInt(value.index);
            buf.writeVarInt(value.destination);
            buf.writeUtf(value.label, PrizmodLayout.MAX_NAME * 2);
            buf.writeVarInt(value.entries.size());
            value.entries.forEach(buf::writeUUID);
            buf.writeBoolean(value.expectedTarget != null);
            if (value.expectedTarget != null) buf.writeUUID(value.expectedTarget);
        },
        buf -> {
            Action action = buf.readEnum(Action.class);
            int index = buf.readVarInt(),
                destination = buf.readVarInt();
            String label = buf.readUtf(PrizmodLayout.MAX_NAME * 2);
            int count = buf.readVarInt();
            if (count < 0 || count > PrizmodLayout.PAGE_SIZE) throw new IllegalArgumentException("Invalid move size");
            var entries = new ArrayList<UUID>(count);
            for (int i = 0; i < count; i++) entries.add(buf.readUUID());
            return new C2SOrganizePrizmod(
                action,
                index,
                destination,
                label,
                List.copyOf(entries),
                buf.readBoolean() ? buf.readUUID() : null
            );
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SOrganizePrizmod packet, ServerPlayer player) {
        if(com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades.isTrading(player))return;
        if (
            !(player.containerMenu instanceof PrizmodMenu menu) ||
            !menu.stillValid(player) ||
            !PlayerRequestLimits.allow(player, "prizmod_organize", 2)
        ) return;
        var data = player.getData(ModAttachments.PRIZMOD.get());
        var layout = data.layout();
        switch (packet.action) {
            case CREATE -> layout.create();
            case RENAME -> layout.rename(packet.index, packet.label);
            case DELETE -> layout.delete(packet.index);
            case REORDER -> layout.shiftPage(packet.index, packet.destination);
            case MOVE -> layout.move(packet.entries, packet.destination, packet.expectedTarget);
            case FAVORITE -> {
                if (packet.entries.size() == 1 && data.findAnywhere(packet.entries.getFirst()).isPresent()) {
                    layout.toggleFavorite(packet.entries.getFirst());
                }
            }
        }
        ModSnapshotSender.sendSnapshot(player, data);
    }
}
