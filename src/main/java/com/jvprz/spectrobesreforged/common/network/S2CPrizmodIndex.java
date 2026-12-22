package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The player's species index: each species they have owned and a bit per color variant seen.
 * Sent with the Prizmod sync, only when it changed.
 */
public record S2CPrizmodIndex(Map<String, Integer> discovered) implements CustomPacketPayload {

    private static final int MAX_SPECIES = 1024;

    public S2CPrizmodIndex {
        if (discovered.size() > MAX_SPECIES) throw new IllegalArgumentException("Too many index species");
        discovered = Map.copyOf(discovered);
    }

    public static final Type<S2CPrizmodIndex> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "prizmod_index")
    );

    public static final StreamCodec<FriendlyByteBuf, S2CPrizmodIndex> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeVarInt(packet.discovered.size());
            packet.discovered.forEach((species, variants) -> {
                buf.writeUtf(species, 64);
                buf.writeByte(variants);
            });
        },
        buf -> {
            int count = buf.readVarInt();
            if (count < 0 || count > MAX_SPECIES) throw new IllegalArgumentException("Invalid index size");
            var discovered = new TreeMap<String, Integer>();
            for (int i = 0; i < count; i++) {
                String species = buf.readUtf(64);
                int variants = buf.readByte() & 0b111;
                if (!species.matches("[a-z0-9_]{1,64}")) throw new IllegalArgumentException("Invalid index species");
                discovered.put(species, variants);
            }
            return new S2CPrizmodIndex(discovered);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
