package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Changes to a Prizmod since the last snapshot or delta the server sent this player.
 *
 * <p>Only box entries whose data changed travel in full. The box order is sent as plain ids, and
 * only when it changed (moves, removals, new entries). Team and baby slots are always included
 * because they are at most seven entries. The layout is included only when it changed.
 *
 * @param boxOrder ids of the whole box in order, or {@code null} when the order is unchanged
 * @param upserts box entries that are new or whose data changed
 * @param layout the new layout, or {@code null} when unchanged
 */
public record S2CPrizmodDelta(
    List<UUID> boxOrder,
    List<S2CPrizmodSnapshot.Entry> upserts,
    List<S2CPrizmodSnapshot.Entry> team,
    S2CPrizmodSnapshot.Entry baby,
    PrizmodLayout layout
) implements CustomPacketPayload {

    public static final Type<S2CPrizmodDelta> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "prizmod_delta")
    );

    public static final StreamCodec<FriendlyByteBuf, S2CPrizmodDelta> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeBoolean(p.boxOrder != null);
            if (p.boxOrder != null) {
                buf.writeVarInt(p.boxOrder.size());
                p.boxOrder.forEach(buf::writeUUID);
            }
            buf.writeVarInt(p.upserts.size());
            p.upserts.forEach(e -> S2CPrizmodSnapshot.writeEntry(buf, e));
            buf.writeVarInt(p.team.size());
            for (var e : p.team) {
                buf.writeBoolean(e != null);
                if (e != null) S2CPrizmodSnapshot.writeEntry(buf, e);
            }
            buf.writeBoolean(p.baby != null);
            if (p.baby != null) S2CPrizmodSnapshot.writeEntry(buf, p.baby);
            buf.writeBoolean(p.layout != null);
            if (p.layout != null) S2CPrizmodSnapshot.writeLayout(buf, p.layout);
        },
        buf -> {
            List<UUID> order = null;
            if (buf.readBoolean()) {
                int count = S2CPrizmodSnapshot.readSize(buf, S2CPrizmodSnapshot.MAX_ENTRIES);
                order = new ArrayList<>(count);
                for (int i = 0; i < count; i++) order.add(buf.readUUID());
            }
            int upsertCount = S2CPrizmodSnapshot.readSize(buf, S2CPrizmodSnapshot.MAX_ENTRIES);
            List<S2CPrizmodSnapshot.Entry> upserts = new ArrayList<>(upsertCount);
            for (int i = 0; i < upsertCount; i++) upserts.add(S2CPrizmodSnapshot.readEntry(buf));
            int teamCount = S2CPrizmodSnapshot.readSize(buf, 6);
            List<S2CPrizmodSnapshot.Entry> team = new ArrayList<>(teamCount);
            for (int i = 0; i < teamCount; i++) team.add(buf.readBoolean() ? S2CPrizmodSnapshot.readEntry(buf) : null);
            var baby = buf.readBoolean() ? S2CPrizmodSnapshot.readEntry(buf) : null;
            var layout = buf.readBoolean() ? S2CPrizmodSnapshot.readLayout(buf) : null;
            return new S2CPrizmodDelta(order, upserts, team, baby, layout);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
