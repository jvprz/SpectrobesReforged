package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The fighters other players have out in the same vortex raid; an empty list clears the HUD. */
public record S2CRaidAllies(List<Ally> allies) implements CustomPacketPayload {
    public static final int MAX = 6;

    /** One ally's fighter: owner name, species, color variant and world health. */
    public record Ally(String player, String species, int color, float health, float maxHealth) {}

    public static final Type<S2CRaidAllies> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "raid_allies"));

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CRaidAllies> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> {
            int count = Math.min(MAX, value.allies.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                var ally = value.allies.get(i);
                buf.writeUtf(ally.player(), 16);
                buf.writeUtf(ally.species(), 256);
                buf.writeVarInt(ally.color());
                buf.writeFloat(ally.health());
                buf.writeFloat(ally.maxHealth());
            }
        },
        buf -> {
            int count = Math.min(MAX, buf.readVarInt());
            var allies = new ArrayList<Ally>(count);
            for (int i = 0; i < count; i++)
                allies.add(new Ally(buf.readUtf(16), buf.readUtf(256), buf.readVarInt(), buf.readFloat(), buf.readFloat()));
            return new S2CRaidAllies(List.copyOf(allies));
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
