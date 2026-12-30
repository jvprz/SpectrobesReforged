package com.jvprz.spectrobesreforged.common.network;

import static org.junit.jupiter.api.Assertions.*;

import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeProgress;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class PrizmodSnapshotTest {

    @Test
    void newSnapshotPreservesTrainingAndEmptyTeamSlots() {
        var entry = new S2CPrizmodSnapshot.Entry(
            UUID.randomUUID(),
            "komainu",
            2,
            "CHILD",
            5,
            125,
            100,
            70,
            60,
            12,
            5,
            4,
            3,
            new SpectrobeProgress(45, true, 100, 2, true),
            "corona"
        );
        var packet = new S2CPrizmodSnapshot(List.of(entry), Arrays.asList(null, entry, null, null, null, null), entry);
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CPrizmodSnapshot.STREAM_CODEC.encode(buf, packet);
            assertEquals(packet, S2CPrizmodSnapshot.STREAM_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void oversizedSnapshotIsRejected() {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buf.writeVarInt(S2CPrizmodSnapshot.MAX_ENTRIES + 1);
            assertThrows(IllegalArgumentException.class, () -> S2CPrizmodSnapshot.STREAM_CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }
}
