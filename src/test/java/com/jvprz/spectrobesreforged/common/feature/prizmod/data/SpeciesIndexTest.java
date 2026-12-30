package com.jvprz.spectrobesreforged.common.feature.prizmod.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodIndexPanel;
import com.jvprz.spectrobesreforged.common.network.S2CGameData;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodIndex;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/** The Prizmod species index: recording, saving, syncing and listing discovered species. */
class SpeciesIndexTest {

    private static SpectrobeEntry entry(String species, int color, String stage) {
        return new SpectrobeEntry(UUID.randomUUID(), species, color, stage, 1, 60, 60, 40, 30, 0, 0, 0, 0);
    }

    @Test
    void ownedSpeciesAndColorsAreRecordedOnceAndKeptAfterTrading() {
        var data = new PrizmodData();
        var traded = entry("spiko", 2, "CHILD");
        data.addToBox(entry("komainu", 0, "CHILD"));
        data.addToBox(entry("komainu", 1, "CHILD"));
        data.addToBox(traded);
        data.setBabySlot(entry("nagu", 0, "CHILD"));
        data.setTeamSlot(0, entry("vilar", 9, "ADULT"));

        assertTrue(data.recordDiscoveries());
        assertEquals(Map.of("komainu", 0b011, "spiko", 0b100, "nagu", 0b001, "vilar", 0b100), data.discovered());
        assertFalse(data.recordDiscoveries(), "Nothing new the second time");

        data.removeFromBox(traded.id());
        data.recordDiscoveries();
        assertEquals(0b100, data.discovered().get("spiko"), "The index is a history: trading away keeps the entry");
    }

    @Test
    void theIndexIsSavedAndOldSavesStartEmpty() {
        var data = new PrizmodData();
        data.addToBox(entry("aoi", 1, "CHILD"));
        data.recordDiscoveries();
        var saved = PrizmodData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var loaded = PrizmodData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(Map.of("aoi", 0b010), loaded.discovered());

        saved.getAsJsonObject().remove("discovered");
        var old = PrizmodData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertTrue(old.discovered().isEmpty());
        assertTrue(old.recordDiscoveries(), "Older saves fill the index from what they own");
        assertEquals(Map.of("aoi", 0b010), old.discovered());
    }

    @Test
    void theIndexPacketRoundTripsAndRejectsBadData() {
        var packet = new S2CPrizmodIndex(Map.of("komainu", 0b111, "aoi", 0b001));
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CPrizmodIndex.STREAM_CODEC.encode(buf, packet);
            assertEquals(packet, S2CPrizmodIndex.STREAM_CODEC.decode(buf));
            buf.clear();
            buf.writeVarInt(1);
            buf.writeUtf("../evil");
            buf.writeByte(1);
            assertThrows(IllegalArgumentException.class, () -> S2CPrizmodIndex.STREAM_CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }

    @Test
    void speciesNumbersAndElementsTravelWithTheGameData() {
        var snapshot = new S2CGameData.Snapshot(
            Map.of("komainu", 3, "aoi", 2),
            List.of(),
            Map.of(),
            Map.of(),
            Map.of("komainu", new S2CGameData.IndexEntry(1, "corona"), "aoi", new S2CGameData.IndexEntry(15, "flash"))
        );
        var copy = new Gson().fromJson(new Gson().toJson(snapshot), S2CGameData.Snapshot.class);
        assertEquals(snapshot.index(), copy.index());
        assertThrows(IllegalArgumentException.class, () -> new S2CGameData.Snapshot(
            Map.of("komainu", 3), List.of(), Map.of(), Map.of(), Map.of("ghost", new S2CGameData.IndexEntry(99, "flash"))
        ));
    }

    @Test
    void theIndexListsEverySpeciesInNumberOrder() {
        var rows = PrizmodIndexPanel.rows(
            Map.of(
                "spiko", new S2CGameData.IndexEntry(10, "aurora"),
                "komainu", new S2CGameData.IndexEntry(1, "corona"),
                "aoi", new S2CGameData.IndexEntry(15, "flash")
            ),
            Map.of("spiko", 0b101)
        );
        assertEquals(List.of("komainu", "spiko", "aoi"), rows.stream().map(PrizmodIndexPanel.Row::species).toList());
        assertFalse(rows.get(0).discovered());
        assertTrue(rows.get(1).discovered());
        assertEquals(2, rows.get(1).colorsSeen());
    }

    @Test
    void evolutionLinesTravelWithTheIndexAndOldDataStillReads() {
        var snapshot = new S2CGameData.Snapshot(
            Map.of("komainu", 3, "spiko", 3),
            List.of(),
            Map.of(),
            Map.of(),
            Map.of(
                "komainu", new S2CGameData.IndexEntry(28, "corona", "komanoto", "komadoros"),
                "spiko", new S2CGameData.IndexEntry(10, "aurora")
            )
        );
        var copy = new Gson().fromJson(new Gson().toJson(snapshot), S2CGameData.Snapshot.class);
        assertEquals(snapshot.index(), copy.index());
        // A server without the line fields sends entries that read as lines with no later forms.
        var old = new Gson().fromJson("{\"number\":10,\"element\":\"aurora\"}", S2CGameData.IndexEntry.class);
        assertEquals("", old.adult());
        assertEquals("", old.evolved());
        assertThrows(IllegalArgumentException.class, () -> new S2CGameData.IndexEntry(1, "corona", "Bad/Key", ""));

        var rows = PrizmodIndexPanel.rows(copy.index(), Map.of("komainu", 0b111));
        assertEquals("komainu", rows.get(1).species());
        assertTrue(rows.get(1).evolves());
        assertEquals("komadoros", rows.get(1).evolved());
        assertFalse(rows.get(0).evolves());
        assertEquals(3, rows.get(1).colorsSeen());
    }

    @Test
    void baseStatsAndBiomesTravelWithTheIndexAndBadListsAreDropped() {
        var entry = new S2CGameData.IndexEntry(1, "corona", "komanoto", "", List.of(120, 200, 65, 125, 55, 105),
            List.of("minecraft:savanna_plateau", "minecraft:savanna"));
        var copy = new Gson().fromJson(new Gson().toJson(entry), S2CGameData.IndexEntry.class);
        assertEquals(entry, copy);
        assertEquals(List.of("minecraft:savanna", "minecraft:savanna_plateau"), copy.biomes());
        assertEquals(List.of(), new S2CGameData.IndexEntry(1, "corona", "", "", List.of(1, 2), null).stats());
        var old = new Gson().fromJson("{\"number\":10,\"element\":\"aurora\"}", S2CGameData.IndexEntry.class);
        assertEquals(List.of(), old.stats());
        assertEquals(List.of(), old.biomes());
    }

    @Test
    void aPlayableAdultIsShownInItsChildsLineNotAsALineOfItsOwn() {
        var rows = PrizmodIndexPanel.rows(
            Map.of(
                "komainu", new S2CGameData.IndexEntry(1, "corona", "komanoto", "komadoros"),
                "komanoto", new S2CGameData.IndexEntry(2, "corona"),
                "spiko", new S2CGameData.IndexEntry(4, "aurora")
            ),
            Map.of("komanoto", 0b001)
        );
        assertEquals(List.of("komainu", "spiko"), rows.stream().map(PrizmodIndexPanel.Row::species).toList());
        assertEquals("komanoto", rows.get(0).adult());
    }

    @Test
    void theIndexScrollsByWholeRowsAndNeverPastTheEnd() {
        assertEquals(0, PrizmodIndexPanel.maxScroll(4, 6));
        assertEquals(16, PrizmodIndexPanel.maxScroll(22, 6));
        assertEquals(21, PrizmodIndexPanel.maxScroll(22, 0));
    }
}
