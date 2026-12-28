package com.jvprz.spectrobesreforged.common.feature.prizmod;

import static org.junit.jupiter.api.Assertions.*;

import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** Prizmod backups: the saved copy reads back the same, and only the newest files are kept. */
class PrizmodBackupsTest {

    private static SpectrobeEntry entry(String species, int level) {
        return new SpectrobeEntry(UUID.randomUUID(), species, 0, "CHILD", level, 60, 50, 40, 30, 2, 1, 0, 0);
    }

    @Test
    void backupRoundTripKeepsTheWholeCollection() {
        var data = new PrizmodData();
        var boxed = entry("komainu", 3);
        var lead = entry("spikan", 7);
        var child = entry("nagu", 1);
        data.addToBox(boxed);
        data.setTeamSlot(2, lead);
        data.setBabySlot(child);
        data.recordDiscoveries();

        var tag = PrizmodBackups.encode(data);
        var restored = PrizmodBackups.decode(tag).orElseThrow();
        assertEquals(List.of(boxed), restored.getBox());
        assertEquals(Optional.of(lead), restored.getTeamSlot(2));
        assertEquals(Optional.of(child), restored.getBabySlot());
        assertEquals(data.discovered(), restored.discovered());
        assertEquals(tag, PrizmodBackups.encode(restored), "An unchanged collection encodes the same, so it is not saved twice");
    }

    @Test
    void unreadableCopiesAreRejected() {
        assertTrue(PrizmodBackups.decode(new CompoundTag()).isEmpty());
    }

    @Test
    void onlyTimestampNamesAreAccepted() {
        assertTrue(PrizmodBackups.validName("20261228-101500.nbt"));
        assertTrue(PrizmodBackups.validName("20261228-101500-2.nbt"));
        assertFalse(PrizmodBackups.validName("../level.dat"));
        assertFalse(PrizmodBackups.validName("20261228-101500.nbt/../../x"));
        assertFalse(PrizmodBackups.validName(null));
    }

    @Test
    void pruningKeepsTheNewestFive() {
        var names = List.of("20261228-100000.nbt", "20261228-100000-1.nbt", "20261228-090000.nbt",
            "20261228-110000.nbt", "20261227-235959.nbt", "20261228-120000.nbt", "20261228-100000-10.nbt", "notes.txt");
        assertEquals(List.of("20261227-235959.nbt", "20261228-090000.nbt"), PrizmodBackups.excess(names, 5));
        assertEquals(List.of(), PrizmodBackups.excess(names.subList(0, 3), 5));
    }
}
