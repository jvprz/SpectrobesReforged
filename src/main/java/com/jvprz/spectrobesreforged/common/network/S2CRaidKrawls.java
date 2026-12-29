package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The first Krawl still standing in the player's vortex raid, in wave order (each wave's leader first), how many
 * stand in all and how many players take part. An empty list clears the raid HUD.
 */
public record S2CRaidKrawls(int players, int standing, List<Krawl> krawls) implements CustomPacketPayload {
    /** The HUD's single row: nine compact slots at most (eight and "+N" when more stand). */
    public static final int MAX = 9;

    public record Krawl(UUID id, String key, String element, boolean leader, float health, float maxHealth) {}

    public static final S2CRaidKrawls NONE = new S2CRaidKrawls(0, 0, List.of());

    public static final Type<S2CRaidKrawls> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "raid_krawls"));

    public static final StreamCodec<RegistryFriendlyByteBuf, S2CRaidKrawls> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> {
            buf.writeVarInt(value.players);
            buf.writeVarInt(value.standing);
            int count = Math.min(MAX, value.krawls.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                var krawl = value.krawls.get(i);
                UUIDUtil.STREAM_CODEC.encode(buf, krawl.id());
                buf.writeUtf(krawl.key(), 64);
                buf.writeUtf(krawl.element(), 16);
                buf.writeBoolean(krawl.leader());
                buf.writeFloat(krawl.health());
                buf.writeFloat(krawl.maxHealth());
            }
        },
        buf -> {
            int players = buf.readVarInt();
            int standing = buf.readVarInt();
            int count = Math.min(MAX, buf.readVarInt());
            var krawls = new ArrayList<Krawl>(count);
            for (int i = 0; i < count; i++)
                krawls.add(new Krawl(UUIDUtil.STREAM_CODEC.decode(buf), buf.readUtf(64), buf.readUtf(16), buf.readBoolean(), buf.readFloat(), buf.readFloat()));
            return new S2CRaidKrawls(players, standing, List.copyOf(krawls));
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
