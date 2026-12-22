package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.loader.SpectrobeSpeciesLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CompanionTemperamentTest {

    private static CompanionTemperament of(String key) throws Exception {
        var file = Path.of("src/main/resources/data/spectrobesreforged/entity/spectrobe/" + key + ".json");
        var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        return SpectrobeSpeciesLoader.parse(json).companion().temperament();
    }

    @Test
    void pursuitSlowsNearTheOwnerAndIsBoundedForEverySpecies() throws Exception {
        for (String key : new String[] { "komainu", "spiko", "vilar", "segu", "inkana", "shakin", "zoza", "harumi" }) {
            var profile = of(key);
            assertTrue(profile.followSpeed(3) < profile.followSpeed(9), key);
            assertEquals(profile.followSpeed(0), profile.followSpeed(3), .00001);
            assertTrue(profile.followSpeed(100) <= 1.45, key);
            assertTrue(profile.followSpeed(3) > .5, key);
        }
        assertTrue(CompanionTemperament.DEFAULT.followSpeed(3) > .5);
    }

    @Test
    void calmerSpeciesReallyHaveLongerPausesAndSlowerPursuit() throws Exception {
        var active = of("komainu");
        var calm = of("segu");
        assertTrue(calm.curiosityInterval() > active.curiosityInterval());
        assertTrue(calm.strollInterval() > active.strollInterval());
        assertTrue(calm.followSpeed(7) < active.followSpeed(7));
    }
}
