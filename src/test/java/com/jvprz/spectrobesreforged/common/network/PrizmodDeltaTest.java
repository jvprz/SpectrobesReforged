package com.jvprz.spectrobesreforged.common.network;

import static org.junit.jupiter.api.Assertions.*;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeProgress;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class PrizmodDeltaTest {

    private static S2CPrizmodSnapshot.Entry entry(UUID id, int level) {
        return new S2CPrizmodSnapshot.Entry(id, "komainu", 0, "CHILD", level, 100, 90, 50, 40, 1, 0, 0, 0,
            new SpectrobeProgress(10, false, 100, 0, false), "corona");
    }

    private static ClientPrizmodState.Entry client(UUID id, int level) {
        return new ClientPrizmodState.Entry(id, "komainu", 0, "CHILD", level, 100, 90, 50, 40, 1, 0, 0, 0,
            new SpectrobeProgress(10, false, 100, 0, false), "corona");
    }

    private static S2CPrizmodDelta roundTrip(S2CPrizmodDelta packet) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CPrizmodDelta.STREAM_CODEC.encode(buf, packet);
            var decoded = S2CPrizmodDelta.STREAM_CODEC.decode(buf);
            assertEquals(0, buf.readableBytes());
            return decoded;
        } finally {
            buf.release();
        }
    }

    @Test
    void deltaWithoutOrderOrLayoutRoundTrips() {
        var changed = entry(UUID.randomUUID(), 7);
        var packet = new S2CPrizmodDelta(null, List.of(changed), Arrays.asList(changed, null, null, null, null, null),
            null, null);
        assertEquals(packet, roundTrip(packet));
    }

    @Test
    void deltaWithOrderAndLayoutRoundTrips() {
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var layout = new PrizmodLayout(List.of("Main"), Map.of(a, 0, b, 1), List.of(b));
        var packet = new S2CPrizmodDelta(List.of(b, a), List.of(), Arrays.asList(null, null, null, null, null, null),
            entry(UUID.randomUUID(), 1), layout);
        assertEquals(packet, roundTrip(packet));
    }

    @Test
    void oneChangedEntryIsFarSmallerThanTheWholeBox() {
        var box = new ArrayList<S2CPrizmodSnapshot.Entry>();
        for (int i = 0; i < 300; i++) box.add(entry(UUID.randomUUID(), 1));
        var team = Arrays.<S2CPrizmodSnapshot.Entry>asList(null, null, null, null, null, null);
        var full = new FriendlyByteBuf(Unpooled.buffer());
        var delta = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CPrizmodSnapshot.STREAM_CODEC.encode(full, new S2CPrizmodSnapshot(box, team, null));
            S2CPrizmodDelta.STREAM_CODEC.encode(delta, new S2CPrizmodDelta(null, List.of(box.get(5)), team, null, null));
            assertTrue(delta.readableBytes() * 50 < full.readableBytes(),
                "delta " + delta.readableBytes() + " B vs full " + full.readableBytes() + " B");
        } finally {
            full.release();
            delta.release();
        }
    }

    @Test
    void clientAppliesUpsertsReorderAndRemovals() {
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var c = UUID.randomUUID();
        var empty = Arrays.<ClientPrizmodState.Entry>asList(null, null, null, null, null, null);
        ClientPrizmodState.setSnapshot(List.of(client(a, 1), client(b, 1)), empty, null);

        ClientPrizmodState.applyDelta(null, List.of(client(b, 5)), empty, null, null);
        assertEquals(List.of(client(a, 1), client(b, 5)), ClientPrizmodState.BOX);

        // b removed, c added at the front, a kept.
        ClientPrizmodState.applyDelta(List.of(c, a), List.of(client(c, 2)), empty, null, null);
        assertEquals(List.of(client(c, 2), client(a, 1)), ClientPrizmodState.BOX);

        ClientPrizmodState.setSnapshot(List.of(), List.of(), null);
    }
}
