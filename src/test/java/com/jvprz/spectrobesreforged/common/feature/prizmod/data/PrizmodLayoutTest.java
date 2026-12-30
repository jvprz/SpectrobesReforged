package com.jvprz.spectrobesreforged.common.feature.prizmod.data;

import static org.junit.jupiter.api.Assertions.*;

import com.jvprz.spectrobesreforged.common.network.S2CPrizmodSnapshot;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PrizmodLayoutTest {

    private SpectrobeEntry child() {
        return new SpectrobeEntry(UUID.randomUUID(), "komainu", 0, "CHILD", 1, 60, 60, 40, 30, 0, 0, 0, 0);
    }

    @Test
    void pagesAndSparseSlotsSurviveSaveAndReload() {
        var data = new PrizmodData();
        var a = child();
        var b = child();
        data.addToBox(a);
        data.addToBox(b);
        var layout = data.layout();
        assertEquals(0, layout.positions().get(a.id()));
        assertEquals(1, layout.positions().get(b.id()));
        assertTrue(layout.create());
        assertTrue(layout.rename(1, "Favoritos"));
        assertTrue(layout.move(List.of(a.id()), 80, null));
        layout.toggleFavorite(a.id());
        var saved = PrizmodData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var restored = PrizmodData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(List.of("", "Favoritos"), restored.layout().pages());
        assertEquals(80, restored.layout().positions().get(a.id()));
        assertEquals(1, restored.layout().positions().get(b.id()));
        assertTrue(restored.layout().favorites().contains(a.id()));
        assertEquals(2, restored.getBox().size());
        assertTrue(restored.layout().shiftPage(1, 0));
        assertEquals(17, restored.layout().positions().get(a.id()));
        assertFalse(restored.layout().delete(0));
        var legacy = saved.getAsJsonObject();
        legacy.remove("layout");
        var migrated = PrizmodData.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();
        assertEquals(0, migrated.layout().positions().get(a.id()));
        assertEquals(2, migrated.getBox().size());
    }

    @Test
    void swappingAndGroupMovesAreAtomic() {
        var a = child();
        var b = child();
        var c = child();
        var layout = new PrizmodLayout();
        layout.synchronize(List.of(a, b, c));
        assertTrue(layout.move(List.of(a.id()), 1, b.id()));
        assertEquals(0, layout.positions().get(b.id()));
        assertTrue(layout.create());
        assertFalse(layout.move(List.of(a.id(), b.id()), 2, null));
        assertEquals(1, layout.positions().get(a.id()));
        assertFalse(layout.move(List.of(a.id(), a.id()), 63, null));
        assertTrue(layout.move(List.of(b.id(), a.id()), 68, null));
        assertEquals(68, layout.positions().get(b.id()));
        assertEquals(69, layout.positions().get(a.id()));
        assertEquals(2, layout.positions().get(c.id()));
        assertEquals(3, layout.positions().size());
    }

    @Test
    void savesWithSixByFivePagesKeepEachSpectrobeOnItsPage() {
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var legacy = new com.google.gson.JsonObject();
        var pages = new com.google.gson.JsonArray();
        pages.add("");
        pages.add("Aurora");
        legacy.add("pages", pages);
        var positions = new com.google.gson.JsonObject();
        positions.addProperty(a.toString(), 29);
        positions.addProperty(b.toString(), 31);
        legacy.add("positions", positions);
        legacy.add("favorites", new com.google.gson.JsonArray());
        var layout = PrizmodLayout.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();
        assertEquals(29, layout.positions().get(a));
        assertEquals(PrizmodLayout.PAGE_SIZE + 1, layout.positions().get(b));
        var saved = PrizmodLayout.CODEC.encodeStart(JsonOps.INSTANCE, layout).getOrThrow();
        assertEquals(layout, PrizmodLayout.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void pagesAndPositionsReachTheClient() {
        var id = UUID.randomUUID();
        var layout = new PrizmodLayout(List.of("", "Aurora"), java.util.Map.of(id, 48), List.of(id));
        var packet = new S2CPrizmodSnapshot(
            List.of(),
            List.of(),
            null,
            layout
        );
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            var codec = S2CPrizmodSnapshot.STREAM_CODEC;
            codec.encode(buf, packet);
            assertEquals(packet, codec.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void equippingAChildReturnsTheFormerCompanionToTheSourceSlot() {
        var data = new PrizmodData();
        var incoming = child();
        var former = child();
        data.addToBox(incoming);
        data.setBabySlot(former);
        var layout = data.layout();
        assertTrue(layout.create());
        assertTrue(layout.move(List.of(incoming.id()), 42, null));
        assertTrue(PrizmodTransfers.move(data, 0, 0, 2, 0, incoming.id()));
        assertEquals(incoming, data.getBabySlot().orElseThrow());
        assertEquals(42, data.layout().positions().get(former.id()));
        assertFalse(data.layout().positions().containsKey(incoming.id()));
    }
}
