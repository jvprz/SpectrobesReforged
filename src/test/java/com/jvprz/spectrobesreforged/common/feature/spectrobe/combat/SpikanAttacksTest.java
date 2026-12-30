package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Spikan's attacks, as its files describe them, keep the shape they had when they were written in code. */
class SpikanAttacksTest {

    private static AttackDefinition attack(String name) throws IOException {
        return Attacks.parse(JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/spectrobesreforged/attacks/" + name + ".json"))));
    }

    @Test
    void tailSweepReachesThreeBlocksAllAround() throws IOException {
        var sweep = attack("tail_sweep");
        assertEquals("sweep", sweep.move());
        assertEquals(3, sweep.sweep().radius());
        assertEquals(10, sweep.sweep().tick());
    }

    @Test
    void hammerlashReleasesThreeDistinctNineBlockWaves() throws IOException {
        var hammerlash = attack("hammerlash");
        var wave = hammerlash.wave();
        int launches = 0, steps = 0;
        for (int tick = 1; tick <= hammerlash.ticks(); tick++) {
            int step = wave.step(tick);
            if (step == 0) {
                assertEquals(20 + 12 * launches, tick);
                assertEquals(launches++, wave.index(tick));
            }
            if (step >= 0) assertEquals(steps++ % 9, step);
        }
        assertEquals(3, launches);
        assertEquals(27, steps);
        assertEquals(36, hammerlash.animationEnd());
    }
}
