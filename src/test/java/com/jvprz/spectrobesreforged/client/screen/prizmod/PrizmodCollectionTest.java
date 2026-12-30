package com.jvprz.spectrobesreforged.client.screen.prizmod;

import static org.junit.jupiter.api.Assertions.*;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeProgress;
import java.util.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PrizmodCollectionTest {

    private static ClientPrizmodState.Entry entry(UUID id, String species, String element, int level, String stage,
            boolean crowned, int hpCur) {
        return new ClientPrizmodState.Entry(id, species, 0, stage, level, 100, hpCur, 10, 10, 0, 0, 0, 0,
            new SpectrobeProgress(0, crowned, 50, 0, false), element);
    }

    private final UUID komainu = UUID.randomUUID(), spiko = UUID.randomUUID(), aoi = UUID.randomUUID(),
        teamMember = UUID.randomUUID(), baby = UUID.randomUUID();

    private void load(PrizmodLayout layout) {
        var team = new ArrayList<ClientPrizmodState.Entry>(Collections.nCopies(6, null));
        team.set(2, entry(teamMember, "kubaku", "aurora", 9, "ADULT", false, 100));
        ClientPrizmodState.setSnapshot(
            List.of(
                entry(komainu, "komainu", "corona", 5, "CHILD", false, 100),
                entry(spiko, "spiko", "aurora", 12, "CHILD", true, 0),
                entry(aoi, "aoi", "flash", 3, "ADULT", false, 100)
            ),
            team,
            entry(baby, "nagu", "aurora", 1, "CHILD", false, 100),
            layout
        );
    }

    @AfterEach
    void reset() {
        ClientPrizmodState.setSnapshot(List.of(), List.of(), null);
    }

    @Test
    void findLocatesBoxTeamAndCompanionAndCountsEverything() {
        load(new PrizmodLayout());
        var collection = new PrizmodCollection();
        assertEquals(PrizmodHit.BOX, collection.find(spiko).type());
        assertEquals(1, collection.find(spiko).index());
        assertEquals(new PrizmodHit(PrizmodHit.TEAM, 2, ClientPrizmodState.TEAM.get(2)), collection.find(teamMember));
        assertEquals(PrizmodHit.BABY, collection.find(baby).type());
        assertNull(collection.find(UUID.randomUUID()));
        assertNull(collection.find(null));
        assertEquals(5, collection.total());
    }

    @Test
    void filtersSearchAndSortChooseTheVisibleEntries() {
        load(new PrizmodLayout());
        var collection = new PrizmodCollection();
        assertTrue(collection.manual(""));
        assertEquals(3, collection.entries("").size());
        assertEquals(List.of(spiko), ids(collection.entries("spi")));

        collection.cycleFilter(); // corona
        assertFalse(collection.manual(""));
        assertEquals(List.of(komainu), ids(collection.entries("")));
        collection.cycleFilter(); // aurora
        collection.cycleFilter(); // flash
        collection.cycleFilter(); // perfect (crowned)
        assertEquals(List.of(spiko), ids(collection.entries("")));
        collection.cycleFilter(); // favorites
        collection.cycleFilter(); // back to all
        assertEquals(0, collection.filter());

        collection.cycleSort(); // by name
        assertEquals(List.of(aoi, komainu, spiko), ids(collection.entries("")));
        collection.cycleSort(); // by level, highest first
        assertEquals(List.of(spiko, komainu, aoi), ids(collection.entries("")));
    }

    @Test
    void manualPagesPlaceEntriesAtTheirSavedSlots() {
        var layout = new PrizmodLayout(List.of("Main", "Second"), Map.of(komainu, PrizmodLayout.PAGE_SIZE + 1, spiko, 0, aoi, 7), List.of(aoi));
        load(layout);
        var collection = new PrizmodCollection();
        assertEquals(2, collection.pages(""));
        assertEquals(List.of("Main", "Second"), collection.pageNames());
        assertEquals(Set.of(aoi), collection.favorites());
        var first = collection.cells("", 0);
        assertEquals(spiko, first[0].entry().id());
        assertEquals(aoi, first[7].entry().id());
        assertNull(first[1]);
        assertSame(first, collection.cells("", 0), "Unchanged pages are served from the cache");
        assertEquals(komainu, collection.cells("", 1)[1].entry().id());
    }

    @Test
    void onlyAHealthyHeldChildFromTheBoxCanBecomeTheCompanion() {
        load(new PrizmodLayout());
        var collection = new PrizmodCollection();
        assertEquals(komainu, collection.equippableChild(List.of(komainu)).entry().id());
        assertNull(collection.equippableChild(List.of(spiko)), "Fainted");
        assertNull(collection.equippableChild(List.of(aoi)), "Adult");
        assertNull(collection.equippableChild(List.of(baby)), "Already the companion");
        assertNull(collection.equippableChild(List.of(komainu, aoi)), "More than one");
    }

    private static List<UUID> ids(List<PrizmodHit> hits) {
        return hits.stream().map(hit -> hit.entry().id()).toList();
    }
}
