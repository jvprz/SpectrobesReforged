package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.SerumItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Uses the serum in inventory slot {@code slot} on a Spectrobe from the Prizmod. */
public record C2SUseSerum(UUID spectrobe, int slot, int expectedItem) implements CustomPacketPayload {
    public static final Type<C2SUseSerum> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "use_serum")
    );
    public static final StreamCodec<FriendlyByteBuf, C2SUseSerum> STREAM_CODEC = StreamCodec.of(
        (buf, v) -> {
            buf.writeUUID(v.spectrobe);
            buf.writeVarInt(v.slot);
            buf.writeVarInt(v.expectedItem);
        },
        buf -> new C2SUseSerum(buf.readUUID(), buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SUseSerum message, ServerPlayer player) {
        if (com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades.isTrading(player)) return;
        if (!(player.containerMenu instanceof PrizmodMenu menu) || !menu.stillValid(player) || message.slot < 0 || message.slot >= 36) return;
        var stack = player.getInventory().getItem(message.slot);
        if (
            stack.isEmpty() ||
            BuiltInRegistries.ITEM.getId(stack.getItem()) != message.expectedItem ||
            !(stack.getItem() instanceof SerumItem serum)
        ) return;
        if (!PlayerRequestLimits.allow(player, "prizmod_serum", 2)) return;
        String problem = serum.use(player, message.spectrobe, stack);
        if (problem != null) player.displayClientMessage(Component.translatable(problem), true);
        player.getInventory().setChanged();
        player.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, message.slot, stack.copy()));
    }
}
