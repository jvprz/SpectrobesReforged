package com.jvprz.spectrobesreforged.common.feature.excavation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ExcavationPuzzleTest {

    private boolean[] mask() {
        boolean[] result = new boolean[ExcavationPuzzle.CELLS];
        for (int i = 0; i < 10; i++) result[i] = true;
        return result;
    }

    private ExcavationPuzzle revealed(int uncovered, int health, int ticks, boolean damaged) {
        byte[] cells = new byte[ExcavationPuzzle.CELLS];
        for (int i = 0; i < 10; i++) cells[i] = (byte) (ExcavationPuzzle.FOSSIL |
            (i < uncovered ? 0 : ExcavationPuzzle.DUST));
        return ExcavationPuzzle.restore(cells, health, ticks, damaged);
    }

    @Test
    void specimenCanFaceAllFourDirections() {
        int size = ExcavationPuzzle.LEGACY_WIDTH;
        var template = new boolean[size * size];
        template[5 * size + 2] = true;
        template[6 * size + 2] = true;
        template[6 * size + 3] = true;
        assertEquals(
            java.util.List.of(5 * size + 2, 6 * size + 2, 6 * size + 3),
            occupiedCells(ExcavationMasks.rotate(template, 0))
        );
        assertEquals(
            java.util.List.of(2 * size + 25, 2 * size + 26, 3 * size + 25),
            occupiedCells(ExcavationMasks.rotate(template, 1))
        );
        assertEquals(
            java.util.List.of(25 * size + 28, 25 * size + 29, 26 * size + 29),
            occupiedCells(ExcavationMasks.rotate(template, 2))
        );
        assertEquals(
            java.util.List.of(28 * size + 6, 29 * size + 5, 29 * size + 6),
            occupiedCells(ExcavationMasks.rotate(template, 3))
        );
    }

    @Test
    void placementVariesWithoutClippingAndSurvivesRestoringTheBoard() {
        for (String key : new String[] { "komainu", "coronium_c" }) {
            boolean[] original = ExcavationMasks.get(key);
            assertNotNull(original, key);
            var positions = new java.util.HashSet<String>();
            for (int seed = 0; seed < 20; seed++) {
                long placementSeed = new java.util.Random(seed).nextLong();
                boolean[] placed = ExcavationMasks.place(ExcavationMasks.rotate(original, seed % 4), placementSeed);
                var after = occupiedCells(placed);
                assertFalse(after.isEmpty(), key);
                for (int cell : after) {
                    int x = cell % ExcavationPuzzle.WIDTH,
                        y = cell / ExcavationPuzzle.WIDTH;
                    assertTrue(x >= 2 && x < ExcavationPuzzle.WIDTH - 2 && y >= 2 && y < ExcavationPuzzle.HEIGHT - 2);
                }
                var puzzle = new ExcavationPuzzle(placed, placementSeed);
                assertArrayEquals(puzzle.snapshot(), ExcavationPuzzle.restore(puzzle.state()).snapshot());
                positions.add(after.getFirst().toString());
            }
            assertTrue(positions.size() > 1, key);
        }
    }

    private static java.util.List<Integer> occupiedCells(boolean[] mask) {
        var cells = new java.util.ArrayList<Integer>();
        for (int i = 0; i < mask.length; i++) if (mask[i]) cells.add(i);
        return cells;
    }

    @Test
    void repeatedProgressReadsStayCorrectAcrossToolsLayersTicksAndRestore() {
        for (int terrain = 0; terrain <= ExcavationPuzzle.MUD; terrain++) {
            var puzzle = new ExcavationPuzzle(mask(), 42, terrain, 2);
            var random = new java.util.Random(91);
            for (int step = 0; step < 250; step++) {
                int total = 0,
                    exposed = 0;
                for (byte cell : puzzle.snapshot())
                    if ((cell & ExcavationPuzzle.FOSSIL) != 0) {
                        total++;
                        if ((cell & (7 | ExcavationPuzzle.DUST | ExcavationPuzzle.COVER)) == 0) exposed++;
                    }
                int expected = puzzle.overburden() > 0 ? 0 : (exposed * 100) / total;
                assertEquals(expected, puzzle.percent());
                assertEquals(expected, puzzle.percent());
                if (step % 25 == 0) puzzle = ExcavationPuzzle.restore(puzzle.state());
                int tool = step < 2 ? ExcavationPuzzle.TAP : random.nextInt(ExcavationPuzzle.TAP + 1);
                puzzle.work(random.nextInt(10), 0, tool, 5, true);
                puzzle.tick();
            }
        }
    }

    @Test
    void seededLayoutIsStableAndSnapshotsCannotMutateIt() {
        var a = new ExcavationPuzzle(mask(), 123);
        var b = new ExcavationPuzzle(mask(), 123);
        assertArrayEquals(a.snapshot(), b.snapshot());
        byte[] copy = a.snapshot();
        copy[0] = 0;
        assertNotEquals(0, a.cell(0));
    }

    @Test
    void canExtractAtNinetyButNotBeforeOrWhenDestroyed() {
        assertFalse(revealed(8, 100, 0, false).canExtract());
        assertTrue(revealed(9, 100, 0, false).canExtract());
        assertFalse(revealed(10, 0, 0, false).canExtract());
    }

    @Test
    void crownRequiresCompleteUnharmedExcavationWithinSixtySeconds() {
        assertTrue(revealed(10, 100, 1200, false).crowned());
        assertFalse(revealed(10, 100, 1201, false).crowned());
        assertFalse(revealed(9, 100, 100, false).crowned());
        assertFalse(revealed(10, 100, 100, true).crowned());
    }

    @Test
    void blowerClearsDustButCannotDrillRockOrHarmFossil() {
        var p = new ExcavationPuzzle(mask(), 4);
        byte[] before = p.snapshot();
        assertFalse(p.work(0, 0, ExcavationPuzzle.BLOWER));
        assertArrayEquals(before, p.snapshot());
        p = revealed(9, 100, 0, false);
        assertTrue(p.work(9, 0, ExcavationPuzzle.BLOWER));
        assertEquals(100, p.percent());
        assertEquals(100, p.integrity());
    }

    @Test
    void drillRemovesLayersAndLeavesDebrisBeforeFossilCountsAsExposed() {
        boolean[] mask = new boolean[ExcavationPuzzle.CELLS];
        mask[16 * ExcavationPuzzle.WIDTH + 16] = true;
        var p = new ExcavationPuzzle(mask, 1);
        while ((p.cell(16 * ExcavationPuzzle.WIDTH + 16) & 7) > 0) assertTrue(p.work(16, 16, 0));
        assertEquals(100, p.integrity());
        assertEquals(0, p.percent());
        assertTrue(p.work(16, 16, 1));
        assertEquals(100, p.percent());
    }

    @Test
    void drillingExposedFossilDamagesAndEventuallyDestroysIt() {
        var p = revealed(10, 100, 0, false);
        for (int i = 0; i < 220; i++) p.work(0, 0, 0);
        assertEquals(0, p.integrity());
        assertFalse(p.canExtract());
        assertFalse(p.work(0, 0, 1));
    }

    @Test
    void blowerSafelyRemovesTheFinalThinLayer() {
        byte[] cells = new byte[ExcavationPuzzle.CELLS];
        cells[16 * ExcavationPuzzle.WIDTH + 16] = (byte) (ExcavationPuzzle.FOSSIL | 1);
        var p = ExcavationPuzzle.restore(cells, 100, 0, false);
        assertTrue(p.work(16, 16, ExcavationPuzzle.BLOWER));
        assertEquals(100, p.percent());
        assertEquals(100, p.integrity());
        assertTrue(p.crowned());
    }

    @Test
    void accidentalContactHasGraceAndDoesNotBlockNearbyRock() {
        byte[] cells = new byte[ExcavationPuzzle.CELLS];
        cells[16 * ExcavationPuzzle.WIDTH + 16] = ExcavationPuzzle.FOSSIL;
        cells[16 * ExcavationPuzzle.WIDTH + 17] = 3;
        var p = ExcavationPuzzle.restore(cells, 100, 0, false);
        assertTrue(p.work(16, 16, 0));
        assertEquals(2, p.cell(16 * ExcavationPuzzle.WIDTH + 17) & 7);
        assertEquals(100, p.integrity());
        p.work(16, 16, 0);
        p.work(16, 16, 0);
        for (int i = 0; i < 11; i++) p.work(16, 16, 0);
        assertEquals(100, p.integrity());
        p.work(16, 16, 0);
        assertEquals(98, p.integrity());
    }

    @Test
    void sweepingDrillAndBlowerCanRecoverEveryPlayableFossilUnharmed() {
        for (String species : new String[] { "komainu", "inkana", "vilar", "segu", "spiko", "shakin" }) {
            var p = new ExcavationPuzzle(ExcavationMasks.get(species), 42);
            for (int pass = 0; pass < 4; pass++) for (int y = 0; y < 32; y += 3) for (int x = 0; x < 32; x += 3) {
                p.work(x, y, 0);
                p.work(x, y, 1);
            }
            assertTrue(p.canExtract(), species);
            assertEquals(100, p.integrity(), species);
        }
    }

    @Test
    void closingAndRestoringPreservesGridDamageAndTime() {
        var p = new ExcavationPuzzle(mask(), 19);
        p.work(0, 0, 0);
        for (int i = 0; i < 300; i++) p.tick();
        var restored = ExcavationPuzzle.restore(p.snapshot(), p.integrity(), p.elapsedTicks(), p.damaged());
        assertArrayEquals(p.snapshot(), restored.snapshot());
        assertEquals(300, restored.elapsedTicks());
        assertEquals(p.integrity(), restored.integrity());
        assertEquals(p.percent(), restored.percent());
    }

    @Test
    void invalidActionsAndMalformedSavedGridsAreRejected() {
        var p = new ExcavationPuzzle(mask(), 1);
        byte[] before = p.snapshot();
        assertFalse(p.work(-1, 0, 0));
        assertFalse(p.work(ExcavationPuzzle.WIDTH, 0, 0));
        assertFalse(p.work(0, ExcavationPuzzle.HEIGHT, 0));
        assertFalse(p.work(0, 0, 99));
        assertArrayEquals(before, p.snapshot());
        assertThrows(IllegalArgumentException.class, () -> ExcavationPuzzle.restore(new byte[2], 100, 0, false));
        assertThrows(IllegalArgumentException.class, () ->
            new ExcavationPuzzle(new boolean[ExcavationPuzzle.CELLS], 1)
        );
    }

    @Test
    void everyPlayableSpeciesHasANonEmptySilhouette() {
        for (String species : new String[] { "komainu", "inkana", "vilar", "segu", "spiko", "shakin" }) {
            boolean[] mask = ExcavationMasks.get(species);
            assertNotNull(mask);
            assertEquals(1024, mask.length);
            var puzzle = new ExcavationPuzzle(mask, 4);
            assertEquals(0, puzzle.percent());
        }
    }
}
