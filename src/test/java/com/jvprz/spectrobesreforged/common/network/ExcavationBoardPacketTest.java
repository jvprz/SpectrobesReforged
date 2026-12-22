package com.jvprz.spectrobesreforged.common.network;

import static org.junit.jupiter.api.Assertions.*;

import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class ExcavationBoardPacketTest {

    private static S2CExcavationBoard roundTrip(S2CExcavationBoard packet) {
        var b = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CExcavationBoard.STREAM_CODEC.encode(b, packet);
            var decoded = S2CExcavationBoard.STREAM_CODEC.decode(b);
            assertEquals(0, b.readableBytes());
            return decoded;
        } finally {
            b.release();
        }
    }

    @Test
    void fullBoardRoundTripsEveryCell() {
        byte[] cells = new byte[ExcavationPuzzle.CELLS];
        for (int i = 0; i < cells.length; i++) cells[i] = (byte) (i * 31);
        var decoded = roundTrip(S2CExcavationBoard.full(7, cells));
        assertEquals(7, decoded.container());
        assertTrue(decoded.full());
        assertArrayEquals(cells, decoded.values());
    }

    @Test
    void deltaRoundTripsOnlyChangedCells() {
        int[] indices = { 0, 17, ExcavationPuzzle.CELLS - 1 };
        byte[] values = { (byte) ExcavationPuzzle.FOSSIL, 3, (byte) 0xE0 };
        var decoded = roundTrip(S2CExcavationBoard.delta(9, indices, values));
        assertFalse(decoded.full());
        assertArrayEquals(indices, decoded.indices());
        assertArrayEquals(values, decoded.values());
    }

    @Test
    void deltaIsMuchSmallerThanAFullBoard() {
        var b = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CExcavationBoard.STREAM_CODEC.encode(b, S2CExcavationBoard.delta(1, new int[] { 400 }, new byte[] { 1 }));
            assertTrue(b.readableBytes() < 10, "One changed cell should cost a few bytes");
        } finally {
            b.release();
        }
    }

    @Test
    void malformedBoardsAreRejected() {
        var b = new FriendlyByteBuf(Unpooled.buffer());
        try {
            b.writeVarInt(1);
            b.writeBoolean(false);
            b.writeVarInt(1);
            b.writeVarInt(ExcavationPuzzle.CELLS);
            b.writeByte(0);
            assertThrows(IllegalArgumentException.class, () -> S2CExcavationBoard.STREAM_CODEC.decode(b));
            b.clear();
            b.writeVarInt(1);
            b.writeBoolean(false);
            b.writeVarInt(ExcavationPuzzle.CELLS + 1);
            assertThrows(IllegalArgumentException.class, () -> S2CExcavationBoard.STREAM_CODEC.decode(b));
        } finally {
            b.release();
        }
        assertThrows(IllegalArgumentException.class, () -> S2CExcavationBoard.full(1, new byte[3]));
    }
}
