package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The prism cube bonuses that currently reach the player, one bit per cube (PrismCube ordinal). */
public record S2CCubeBonuses(int mask) implements CustomPacketPayload {
    public static final Type<S2CCubeBonuses> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "cube_bonuses"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CCubeBonuses> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> buf.writeVarInt(value.mask()),
        buf -> new S2CCubeBonuses(buf.readVarInt() & ((1 << 20) - 1))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
