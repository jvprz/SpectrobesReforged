package com.jvprz.spectrobesreforged.common.feature.vortex;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class VortexWaveTest {

    private static final List<VortexRules.Candidate> ALL = List.of(
        new VortexRules.Candidate("blova", "blova", "flash", false),
        new VortexRules.Candidate("viblova", "blova", "aurora", false),
        new VortexRules.Candidate("blovant", "blova", "corona", false),
        new VortexRules.Candidate("plasova", "blova", "flash", true),
        new VortexRules.Candidate("swar", "swar", "corona", false),
        new VortexRules.Candidate("bagrax", "swar", "aurora", false),
        new VortexRules.Candidate("swarmec", "swar", "corona", true),
        new VortexRules.Candidate("swatwig", "swar", "flash", false),
        // A family too small to fill a wave on its own never leads one.
        new VortexRules.Candidate("zepi", "zepi", "corona", false)
    );
    private static final Map<String, String> FAMILY = ALL.stream()
        .collect(Collectors.toMap(VortexRules.Candidate::key, VortexRules.Candidate::family));
    private static final List<String> SPECIAL = List.of("plasova", "swarmec");

    @Test
    void aWaveIsOneLeaderAndTwoFollowersOfOneFamily() {
        var random = new Random(7);
        var families = new HashSet<String>();
        var species = new HashSet<String>();
        for (int i = 0; i < 400; i++) {
            var wave = VortexRules.wave("blova", ALL, random::nextInt);
            assertEquals(2, wave.followers().size());
            var all = wave.all();
            String family = FAMILY.get(wave.leader());
            for (var key : all) assertEquals(family, FAMILY.get(key), "Mixed families: " + all);
            assertTrue(all.stream().filter(SPECIAL::contains).count() <= 1, "At most one special attacker: " + all);
            for (var key : all) assertTrue(Collections.frequency(all, key) <= 2, "At most two of a species: " + all);
            families.add(family);
            species.addAll(all);
        }
        assertEquals(java.util.Set.of("blova", "swar"), families, "Both families lead waves, Zepi never does");
        assertEquals(8, species.size(), "Every member of both families shows up");
    }

    @Test
    void theLeaderLeansToTheBiomeProperty() {
        var random = new Random(11);
        for (int i = 0; i < 200; i++) {
            var leader = VortexRules.wave("blovant", ALL, random::nextInt).leader();
            assertTrue(java.util.Set.of("blovant", "swar", "swarmec").contains(leader), "A hot vortex is led by a Corona Krawl: " + leader);
        }
    }

    @Test
    void withoutAFullFamilyTheClimateKrawlFillsTheWave() {
        var wave = VortexRules.wave("viblova", List.of(new VortexRules.Candidate("viblova", "blova", "aurora", false)), b -> 0);
        assertEquals(List.of("viblova", "viblova", "viblova"), wave.all());
    }
}
