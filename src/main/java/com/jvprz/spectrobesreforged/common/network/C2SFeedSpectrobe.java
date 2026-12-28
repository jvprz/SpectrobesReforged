package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Feeds one mineral to a Spectrobe from the Prizmod. The mineral is in inventory slot {@code slot}, or,
 * when {@code pouchIndex} is not {@link #INVENTORY}, at that index inside the mineral pouch in that slot.
 */
public record C2SFeedSpectrobe(UUID spectrobe, int slot, int pouchIndex, int expectedItem) implements CustomPacketPayload {
    /** {@code pouchIndex} of a mineral lying in the inventory slot itself. */
    public static final int INVENTORY = -1;

    public static final Type<C2SFeedSpectrobe> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "feed_spectrobe")
    );
    public static final StreamCodec<FriendlyByteBuf, C2SFeedSpectrobe> STREAM_CODEC = StreamCodec.of(
        (buf, v) -> {
            buf.writeUUID(v.spectrobe);
            buf.writeVarInt(v.slot);
            buf.writeVarInt(v.pouchIndex + 1);
            buf.writeVarInt(v.expectedItem);
        },
        buf -> new C2SFeedSpectrobe(buf.readUUID(), buf.readVarInt(), buf.readVarInt() - 1, buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SFeedSpectrobe message, ServerPlayer player) {
        if(com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades.isTrading(player))return;
        if (
            !(player.containerMenu instanceof PrizmodMenu menu) ||
            !menu.stillValid(player) ||
            message.slot < 0 ||
            message.slot >= 36 ||
            message.pouchIndex < INVENTORY
        ) return;
        var held = player.getInventory().getItem(message.slot);
        if (message.pouchIndex != INVENTORY) {
            feedFromPouch(message, player, held);
            return;
        }
        var stack = held;
        if (
            stack.isEmpty() ||
            BuiltInRegistries.ITEM.getId(stack.getItem()) != message.expectedItem ||
            !(stack.getItem() instanceof MineralItem mineral)
        ) return;
        if (!PlayerRequestLimits.allow(player, "prizmod_feed", 2)) return;
        mineral.feedTo(player, message.spectrobe, stack, null);
        player.getInventory().setChanged();
        player.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, message.slot, stack.copy()));
    }

    /** The server reads the pouch itself: only a mineral that is really inside can be fed, and exactly one leaves. */
    private static void feedFromPouch(C2SFeedSpectrobe message, ServerPlayer player, ItemStack pouch) {
        if (!(pouch.getItem() instanceof MineralPouchItem)) return;
        var items = MineralPouchItem.items(pouch);
        if (message.pouchIndex >= items.size()) return;
        var stack = items.get(message.pouchIndex);
        if (
            stack.isEmpty() ||
            BuiltInRegistries.ITEM.getId(stack.getItem()) != message.expectedItem ||
            !(stack.getItem() instanceof MineralItem mineral)
        ) return;
        if (!PlayerRequestLimits.allow(player, "prizmod_feed", 2)) return;
        var one = stack.copyWithCount(1);
        // Creative players and the Beta cube keep the mineral: then feedTo leaves the copy untouched.
        if (mineral.feedTo(player, message.spectrobe, one, null) && one.isEmpty())
            MineralPouchItem.shrink(pouch, message.pouchIndex);
        player.getInventory().setChanged();
        player.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, message.slot, pouch.copy()));
    }
}
