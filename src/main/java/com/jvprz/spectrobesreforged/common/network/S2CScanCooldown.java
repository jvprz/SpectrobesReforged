package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record S2CScanCooldown(int remaining,int duration) implements CustomPacketPayload {
    public static final Type<S2CScanCooldown> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID,"scan_cooldown"));
    public S2CScanCooldown {
        if(remaining<0 ||duration<0 ||remaining>duration ||duration>1200)throw new IllegalArgumentException("Invalid scan recharge");
    }
    public static final StreamCodec<RegistryFriendlyByteBuf,S2CScanCooldown> STREAM_CODEC=StreamCodec.of(
            (buf,value)->{buf.writeVarInt(value.remaining());buf.writeVarInt(value.duration());},
            buf->new S2CScanCooldown(buf.readVarInt(),buf.readVarInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
