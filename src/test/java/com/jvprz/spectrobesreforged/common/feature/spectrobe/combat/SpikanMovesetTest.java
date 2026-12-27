package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class TeamCombatTest {
    @Test
    void sweepCoversEveryDirectionButStopsAtThreeBlocks() {
        for (int angle = 0; angle < 360; angle++) {
            Vec3 v = new Vec3(Math.sin(Math.toRadians(angle)), 0, Math.cos(Math.toRadians(angle)));
            assertTrue(SpikanMoveset.inSweep(v.scale(2.99)));
            assertFalse(SpikanMoveset.inSweep(v.scale(3.01)));
        }
    }

    @Test
    void hammerlashReleasesThreeDistinctNineBlockWaves() {
        int launches = 0, steps = 0;
        for (int tick = 0; tick <= 72; tick++) {
            int step = SpikanMoveset.waveStep(tick);
            if (step == 0) assertEquals(20 + 12 * launches++, tick);
            if (step >= 0) assertEquals(steps++ % 9, step);
        }
        assertEquals(3, launches);
        assertEquals(27, steps);
    }
}
