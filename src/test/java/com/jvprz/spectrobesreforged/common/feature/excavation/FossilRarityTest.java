package com.jvprz.spectrobesreforged.common.feature.excavation;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jvprz.spectrobesreforged.common.feature.excavation.FossilRarity.Depth;
import com.jvprz.spectrobesreforged.common.feature.excavation.FossilRarity.Tier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;

class FossilRarityTest {

    private static final Path RESOURCES = Path.of("src/main/resources/data/spectrobesreforged");

    private static JsonObject json(Path p) throws Exception {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    /** element → (species → evolution minerals), straight from the shipped species files. */
    private static Map<String, Map<String, Integer>> roster() throws Exception {
        var result = new TreeMap<String, Map<String, Integer>>();
        try (var files = Files.list(RESOURCES.resolve("entity/spectrobe"))) {
            for (var p : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                var d = json(p);
                result.computeIfAbsent(d.get("type").getAsString(), k -> new TreeMap<>())
                    .put(d.get("key").getAsString(), d.getAsJsonObject("evolution").get("minerals_required").getAsInt());
            }
        }
        return result;
    }

    @Test
    void tiersFollowTheMineralsNeededToEvolve() {
        assertEquals(Tier.COMMON, Tier.of(3));
        assertEquals(Tier.COMMON, Tier.of(4));
        assertEquals(Tier.UNCOMMON, Tier.of(5));
        assertEquals(Tier.RARE, Tier.of(6));
        assertEquals(Tier.RARE, Tier.of(7));
        assertEquals(Tier.COMMON, Tier.of(0), "Unknown species count as common");
    }

    @Test
    void depthIsMeasuredFromTheSurfaceAndDeepslateIsAlwaysDeep() {
        assertEquals(Depth.SHALLOW, Depth.of(60, 64));
        assertEquals(Depth.SHALLOW, Depth.of(52, 64));
        assertEquals(Depth.MIDDLE, Depth.of(51, 64));
        assertEquals(Depth.MIDDLE, Depth.of(16, 64));
        assertEquals(Depth.DEEP, Depth.of(15, 64));
        assertEquals(Depth.DEEP, Depth.of(-1, 2));
        assertEquals(Depth.SHALLOW, Depth.of(150, 155), "Mountains: shallow is relative to their own surface");
    }

    @Test
    void picksFollowTheWeightsAcrossTheWholeRoll() {
        var minerals = Map.of("common", 3, "rare", 7);
        var candidates = List.of("common", "rare");
        // Shallow: common weighs 10, rare 0.5 → rare only in the last 0.5/10.5 of the roll.
        assertEquals("common", FossilRarity.pick(candidates, minerals::get, Depth.SHALLOW, 0));
        assertEquals("common", FossilRarity.pick(candidates, minerals::get, Depth.SHALLOW, 0.95));
        assertEquals("rare", FossilRarity.pick(candidates, minerals::get, Depth.SHALLOW, 0.96));
        assertEquals("rare", FossilRarity.pick(candidates, minerals::get, Depth.SHALLOW, 0.999999));
        assertEquals("", FossilRarity.pick(List.of(), minerals::get, Depth.DEEP, 0.5));
    }

    @Test
    void rareSpeciesHideDeepAndTheSurfaceIsMostlyCommon() throws Exception {
        for (var entry : roster().entrySet()) {
            var minerals = entry.getValue();
            var candidates = List.copyOf(minerals.keySet());
            double shallowCommon = 0;
            for (var key : candidates) {
                double shallow = FossilRarity.chance(key, candidates, minerals::get, Depth.SHALLOW);
                double deep = FossilRarity.chance(key, candidates, minerals::get, Depth.DEEP);
                Tier tier = Tier.of(minerals.get(key));
                if (tier == Tier.COMMON) shallowCommon += shallow;
                if (tier == Tier.RARE) {
                    assertTrue(shallow < 0.03, key + " is rare near the surface: " + shallow);
                    assertTrue(deep > 2.5 * shallow, key + " is much easier to find deep: " + shallow + " → " + deep);
                }
                assertTrue(shallow > 0, key + " can still turn up anywhere");
            }
            assertTrue(shallowCommon > 0.75, entry.getKey() + ": near the surface most fossils are common: " + shallowCommon);
        }
    }

    @Test
    void aFavoriteBiomeTriplesASpeciesWeight() {
        var minerals = Map.of("zoza", 4, "inkana", 4);
        var candidates = List.of("zoza", "inkana");
        assertEquals(0.5, FossilRarity.chance("zoza", candidates, minerals::get, Depth.MIDDLE), 1e-9);
        assertEquals(0.75, FossilRarity.chance("zoza", candidates, minerals::get, "zoza"::equals, Depth.MIDDLE), 1e-9);
        assertEquals("zoza", FossilRarity.pick(candidates, minerals::get, "zoza"::equals, Depth.MIDDLE, 0.74));
        assertEquals("inkana", FossilRarity.pick(candidates, minerals::get, "zoza"::equals, Depth.MIDDLE, 0.76));
    }

    @Test
    void everyChildFavorsBiomesWhereItsElementsFossilsActuallyGenerate() throws Exception {
        var tags = Map.of("corona", "hot", "aurora", "temperate", "flash", "cold");
        var allTagged = new HashSet<String>();
        var perTag = new HashMap<String, Set<String>>();
        for (var tag : tags.values()) {
            var values = new HashSet<String>();
            json(RESOURCES.resolve("tags/worldgen/biome/" + tag + ".json")).getAsJsonArray("values").forEach(v -> values.add(v.getAsString()));
            for (var biome : values) assertTrue(allTagged.add(biome), biome + " belongs to more than one property");
            perTag.put(tag, values);
        }
        assertTrue(allTagged.size() >= 44, "The fossil biomes cover most of the Overworld: " + allTagged.size());
        try (var files = Files.list(RESOURCES.resolve("entity/spectrobe"))) {
            for (var p : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                var d = json(p);
                String key = d.get("key").getAsString();
                var favorites = d.getAsJsonObject("habitat").getAsJsonArray("favorite_biomes");
                assertTrue(favorites.size() >= 1 && favorites.size() <= 3, key);
                var home = perTag.get(tags.get(d.get("type").getAsString()));
                favorites.forEach(f -> assertTrue(home.contains(f.getAsString()), key + " favors " + f + ", where its fossils never generate"));
            }
        }
    }

    @Test
    void stoneOresDropToThreeNowThatShallowPocketsExist() throws Exception {
        for (var element : List.of("corona", "aurora", "flash")) {
            var placed = json(RESOURCES.resolve("worldgen/placed_feature/" + element + "_fossil_ore.json"));
            int count = -1;
            for (var p : placed.getAsJsonArray("placement"))
                if (p.getAsJsonObject().get("type").getAsString().equals("minecraft:count")) count = p.getAsJsonObject().get("count").getAsInt();
            assertEquals(3, count, element);
        }
    }

    @Test
    void shallowPocketsAreAddedNextToTheExistingOresAndStayBuried() throws Exception {
        for (var element : List.of("corona", "aurora", "flash")) {
            var modifier = json(RESOURCES.resolve("neoforge/biome_modifier/add_" + element + "_fossil_ore.json"));
            var features = new ArrayList<String>();
            modifier.getAsJsonArray("features").forEach(f -> features.add(f.getAsString()));
            assertTrue(features.contains("spectrobesreforged:shallow_" + element + "_fossil_ore"), element);

            var configured = json(RESOURCES.resolve("worldgen/configured_feature/shallow_" + element + "_fossil_ore.json"));
            var config = configured.getAsJsonObject("config");
            assertEquals(1.0, config.get("discard_chance_on_air_exposure").getAsDouble(), "Never shows on the surface");
            assertEquals(
                "spectrobesreforged:" + element + "_fossil_ore",
                config.getAsJsonArray("targets").get(0).getAsJsonObject().getAsJsonObject("state").get("Name").getAsString()
            );

            var placed = json(RESOURCES.resolve("worldgen/placed_feature/shallow_" + element + "_fossil_ore.json"));
            var types = new ArrayList<String>();
            JsonObject offset = null;
            for (var p : placed.getAsJsonArray("placement")) {
                types.add(p.getAsJsonObject().get("type").getAsString());
                if (p.getAsJsonObject().get("type").getAsString().equals("minecraft:random_offset")) offset = p.getAsJsonObject();
            }
            assertTrue(types.contains("minecraft:heightmap") && types.contains("minecraft:biome"), element);
            assertNotNull(offset);
            var spread = offset.getAsJsonObject("y_spread");
            assertTrue(spread.get("max_inclusive").getAsInt() <= -3, "At least three blocks of cover");
            assertTrue(-spread.get("min_inclusive").getAsInt() <= Depth.SHALLOW_LIMIT, "Inside the shallow band");
        }
    }
}
