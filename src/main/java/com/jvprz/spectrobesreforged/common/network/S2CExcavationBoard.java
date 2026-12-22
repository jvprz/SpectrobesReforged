package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Excavation board cells for one open menu.
 *
 * <p>A full payload carries all {@link ExcavationPuzzle#CELLS} values and is sent when the menu
 * opens or resynchronizes. Afterwards only the cells that changed since the last tick are sent as
 * index/value pairs. This replaces one container-data packet per cell.
 */
public record S2CExcavationBoard(int container, boolean full, int[] indices, byte[] values)
    implements CustomPacketPayload {

    public S2CExcavationBoard {
        if (full ? values.length != ExcavationPuzzle.CELLS || indices.length != 0
                : indices.length != values.length || indices.length > ExcavationPuzzle.CELLS) {
            throw new IllegalArgumentException("Invalid excavation board payload");
        }
    }

    public static S2CExcavationBoard full(int container, byte[] cells) {
        return new S2CExcavationBoard(container, true, new int[0], cells);
    }

    public static S2CExcavationBoard delta(int container, int[] indices, byte[] values) {
        return new S2CExcavationBoard(container, false, indices, values);
    }

    public static final Type<S2CExcavationBoard> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "excavation_board")
    );

    public static final StreamCodec<FriendlyByteBuf, S2CExcavationBoard> STREAM_CODEC = StreamCodec.of(
        (b, p) -> {
            b.writeVarInt(p.container);
            b.writeBoolean(p.full);
            if (p.full) {
                b.writeBytes(p.values);
                return;
            }
            b.writeVarInt(p.indices.length);
            for (int i = 0; i < p.indices.length; i++) {
                b.writeVarInt(p.indices[i]);
                b.writeByte(p.values[i]);
            }
        },
        b -> {
            int container = b.readVarInt();
            if (b.readBoolean()) {
                byte[] cells = new byte[ExcavationPuzzle.CELLS];
                b.readBytes(cells);
                return full(container, cells);
            }
            int count = b.readVarInt();
            if (count < 0 || count > ExcavationPuzzle.CELLS) throw new IllegalArgumentException("Invalid cell count");
            int[] indices = new int[count];
            byte[] values = new byte[count];
            for (int i = 0; i < count; i++) {
                indices[i] = b.readVarInt();
                if (indices[i] < 0 || indices[i] >= ExcavationPuzzle.CELLS) throw new IllegalArgumentException(
                    "Invalid excavation cell"
                );
                values[i] = b.readByte();
            }
            return delta(container, indices, values);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
