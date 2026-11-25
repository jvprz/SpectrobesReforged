package com.jvprz.spectrobesreforged.common.feature.incubator.logic;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class IncubatorAcousticsTest {

    @Test
    void vibrationsAreStretchedToSixteenAndWeakenWithDistance() {
        assertEquals(16, IncubatorAcoustics.vibrationFrequency(15, 0, 16));
        assertEquals(
            0,
            IncubatorAcoustics.vibrationFrequency(0, 0, 16),
            "Events without a vanilla frequency are ignored"
        );
        assertEquals(0, IncubatorAcoustics.vibrationFrequency(15, 16.01, 16), "Out of range");
        assertEquals(
            1,
            IncubatorAcoustics.vibrationFrequency(1, 15.99, 16),
            "Anything that reaches the incubator counts"
        );
        for (int vanilla = 1; vanilla <= 15; vanilla++) {
            int previous = Integer.MAX_VALUE;
            for (double distance = 0; distance <= 16; distance += 0.25) {
                int frequency = IncubatorAcoustics.vibrationFrequency(vanilla, distance, 16);
                assertTrue(frequency >= 1 && frequency <= 16);
                assertTrue(frequency <= previous, "Never louder further away");
                previous = frequency;
            }
        }
    }

    @Test
    void vibrationFormulaMatchesThePreRefactorIncubator() {
        for (int vanilla = -1; vanilla <= 15; vanilla++) {
            for (double distance = 0; distance <= 17; distance += 0.125) {
                assertEquals(
                    original(vanilla, distance),
                    IncubatorAcoustics.vibrationFrequency(vanilla, distance, 16),
                    "vanilla=" + vanilla + " distance=" + distance
                );
            }
        }
    }

    /** Inline formula from the incubator's listener before it was extracted. */
    private static int original(int vanillaFrequency, double distance) {
        if (vanillaFrequency <= 0 || distance > 16) return 0;
        int baseFrequency = (int) Math.ceil((vanillaFrequency * 16.0) / 15.0);
        double distanceFactor = 1.0 - distance / 16;
        distanceFactor = Math.max(0.0, Math.min(1.0, distanceFactor));
        distanceFactor = Math.sqrt(distanceFactor);
        int finalFrequency = (int) Math.round(baseFrequency * distanceFactor);
        return finalFrequency <= 0 ? 1 : finalFrequency;
    }

    @Test
    void colorBandsAndClamping() {
        assertEquals(0, IncubatorAcoustics.colorForFrequency(0));
        assertEquals(0, IncubatorAcoustics.colorForFrequency(5));
        assertEquals(1, IncubatorAcoustics.colorForFrequency(6));
        assertEquals(1, IncubatorAcoustics.colorForFrequency(10));
        assertEquals(2, IncubatorAcoustics.colorForFrequency(11));
        assertEquals(2, IncubatorAcoustics.colorForFrequency(16));
        assertEquals(0, IncubatorAcoustics.clampFrequency(-3));
        assertEquals(16, IncubatorAcoustics.clampFrequency(40));
        assertEquals(9, IncubatorAcoustics.clampFrequency(9));
    }

    @Test
    void transferStartsAtTheIncubatorAndEndsAtThePlayer() {
        Vec3 start = new Vec3(0.5, 64.65, 0.5);
        Vec3 end = new Vec3(6.0, 65.2, -3.0);
        assertEquals(start, IncubatorEffects.transferPosition(start, end, 0, 30));
        Vec3 arrived = IncubatorEffects.transferPosition(start, end, 30, 30);
        assertEquals(0.0, arrived.distanceTo(end), 1.0e-9, "Spiral closes on arrival");
        Vec3 middle = IncubatorEffects.transferPosition(start, end, 15, 30);
        Vec3 straight = start.add(end.subtract(start).scale(0.5));
        double offset = middle.distanceTo(straight);
        assertTrue(offset > 0.0 && offset <= 0.18 * Math.sqrt(2) + 1.0e-9, "Small spiral mid-way");
        assertEquals(start, IncubatorEffects.transferPosition(start, start, 10, 30), "No direction, no spiral");
    }

    @Test
    void centerIsBetweenFootAndHeadBlocks() {
        BlockPos foot = new BlockPos(10, 64, 10);
        // Facing north: the head is to the west (counter-clockwise).
        assertEquals(new Vec3(10.0, 64.5 + 0.65, 10.5), IncubatorEffects.center(foot, Direction.NORTH));
        assertEquals(new Vec3(10.5, 64.5 + 0.65, 10.5), IncubatorEffects.center(foot));
    }

    @Test
    void fossilPathsResolveToSpeciesKeys() {
        assertEquals("inkana", AwakenedSpectrobes.speciesKey("inkana_fossil"));
        assertEquals("komainu", AwakenedSpectrobes.speciesKey("komainu_fossil"));
        assertNull(AwakenedSpectrobes.speciesKey("_fossil"));
        assertNull(AwakenedSpectrobes.speciesKey("inkana"));
        assertNull(AwakenedSpectrobes.speciesKey("fossil_inkana"));
        assertEquals("Inkana", AwakenedSpectrobes.fallbackName("inkana"));
    }
}
