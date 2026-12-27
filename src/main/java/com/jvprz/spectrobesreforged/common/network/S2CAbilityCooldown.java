package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Ticks until the deployed Spectrobe's ability is ready again, for the HUD. */
public record S2CAbilityCooldown(int remaining) implements CustomPacketPayload {
    public static final Type<S2CAbilityCooldown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "ability_cooldown"));

    public S2CAbilityCooldown {
        if (remaining < 0 || remaining > 1200) throw new IllegalArgumentException("Invalid ability recharge");
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CAbilityCooldown> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> buf.writeVarInt(value.remaining()),
        buf -> new S2CAbilityCooldown(buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
