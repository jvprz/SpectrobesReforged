package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Which team member is out with the player, if any, for the HUD and the Prizmod. */
public record S2CTeamOut(Optional<UUID> out) implements CustomPacketPayload {
    public static final Type<S2CTeamOut> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "team_out"));

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CTeamOut> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> {
            buf.writeBoolean(value.out.isPresent());
            value.out.ifPresent(buf::writeUUID);
        },
        buf -> new S2CTeamOut(buf.readBoolean() ? Optional.of(buf.readUUID()) : Optional.empty())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
