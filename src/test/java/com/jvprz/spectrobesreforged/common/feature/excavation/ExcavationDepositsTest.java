package com.jvprz.spectrobesreforged.common.feature.excavation;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;

class ExcavationDepositsTest {

    private JsonObject load(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream("/" + path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void eachHostKeepsOnlyItsNaturalFossilAndUnchangedNaturalPlacement() throws Exception {
        assertEquals(4, ExcavationDeposits.all().size());
        assertTrue(ExcavationDeposits.all().stream().allMatch(ExcavationDeposits.Deposit::naturalFossil));
        for (String host : new String[] { "frozen", "sandy", "red_sandy", "muddy" }) {
            assertEquals(1, ExcavationDeposits.all().stream().filter(d -> d.host().equals(host)).count());
            var modifier = load(
                "data/spectrobesreforged/neoforge/biome_modifier/add_" + host + "_excavation_deposits.json"
            );
            assertEquals("#spectrobesreforged:excavation/" + host, modifier.get("biomes").getAsString());
            assertEquals(5, modifier.getAsJsonArray("features").size());
            String naturalElement = host.equals("frozen") ? "flash" : host.equals("muddy") ? "aurora" : "corona";
            var actualFeatures = new HashSet<>(
                modifier.getAsJsonArray("features").asList().stream().map(JsonElement::getAsString).toList()
            );
            assertTrue(actualFeatures.contains("spectrobesreforged:" + host + "_" + naturalElement + "_fossil_ore"));
            String family = host.equals("frozen") ? "flashium" : host.equals("muddy") ? "aurorium" : "coronium";
            for (String grade : List.of("c", "b", "a", "a_plus")) {
                String id = host + "_" + grade + "_mineral_ore";
                assertTrue(actualFeatures.contains("spectrobesreforged:" + id));
                // The grade features keep their names but place the host's elemental ore.
                var ore = load("data/spectrobesreforged/worldgen/configured_feature/" + id + ".json")
                    .getAsJsonObject("config")
                    .getAsJsonObject("ore");
                assertEquals("spectrobesreforged:" + host + "_" + family + "_ore", ore.get("Name").getAsString());
                assertEquals(
                    Integer.toString(List.of("c", "b", "a", "a_plus").indexOf(grade)),
                    ore.getAsJsonObject("Properties").get("grade").getAsString()
                );
                assertEquals(
                    "spectrobesreforged:" + id,
                    load("data/spectrobesreforged/worldgen/placed_feature/" + id + ".json").get("feature").getAsString()
                );
            }
            assertFalse(
                load("data/spectrobesreforged/tags/worldgen/biome/excavation/" + host + ".json")
                    .getAsJsonArray("values")
                    .isEmpty()
            );
            var targets = load("data/spectrobesreforged/tags/block/excavation_hosts/" + host + ".json").getAsJsonArray(
                "values"
            );
            assertFalse(targets.isEmpty());
            for (var value : targets) assertNotEquals("minecraft:stone", value.getAsString());
        }
    }

    @Test
    void everyDepositHasGenerationLootAndItemResourcesAndKeepsItsGeology() throws Exception {
        for (var d : ExcavationDeposits.all()) {
            var feature = load("data/spectrobesreforged/worldgen/configured_feature/" + d.id() + ".json");
            assertEquals("spectrobesreforged:excavation_patch", feature.get("type").getAsString());
            var config = feature.getAsJsonObject("config");
            assertEquals("spectrobesreforged:excavation/" + d.host(), config.get("biome_tag").getAsString());
            String family = Map.of(
                "frozen",
                "flashium",
                "sandy",
                "coronium",
                "red_sandy",
                "coronium",
                "muddy",
                "aurorium"
            ).get(d.host());
            assertEquals(
                "spectrobesreforged:" + (d.fossil() ? d.id() : d.host() + "_" + family + "_ore"),
                config.getAsJsonObject("ore").get("Name").getAsString()
            );
            if (!d.fossil()) assertEquals(
                Integer.toString(List.of("c", "b", "a", "a_plus").indexOf(d.grade())),
                config.getAsJsonObject("ore").getAsJsonObject("Properties").get("grade").getAsString()
            );
            assertEquals(
                "minecraft:" +
                    Map.of(
                        "frozen",
                        "blue_ice",
                        "sandy",
                        "sandstone",
                        "red_sandy",
                        "red_sandstone",
                        "muddy",
                        "mud"
                    ).get(d.host()),
                config.getAsJsonObject("host").get("Name").getAsString()
            );
            var placed = load("data/spectrobesreforged/worldgen/placed_feature/" + d.id() + ".json");
            assertEquals("spectrobesreforged:" + d.id(), placed.get("feature").getAsString());
            var pools = load("data/spectrobesreforged/loot_table/blocks/" + d.id() + ".json").getAsJsonArray("pools");
            assertEquals(
                "spectrobesreforged:" + d.id(),
                pools
                    .get(0)
                    .getAsJsonObject()
                    .getAsJsonArray("entries")
                    .get(0)
                    .getAsJsonObject()
                    .get("name")
                    .getAsString()
            );
            for (var entry : pools.get(1).getAsJsonObject().getAsJsonArray("entries")) {
                var components = entry
                    .getAsJsonObject()
                    .getAsJsonArray("functions")
                    .get(0)
                    .getAsJsonObject()
                    .getAsJsonObject("components");
                var site = components.getAsJsonObject("spectrobesreforged:excavation_site");
                assertEquals(d.terrain(), site.get("terrain").getAsInt());
                assertEquals(d.rock(), site.get("rock").getAsInt());
                assertFalse(components.getAsJsonObject("spectrobesreforged:specimen").get("key").getAsString().isEmpty());
            }
            load("assets/spectrobesreforged/blockstates/" + d.id() + ".json");
            var model = load("assets/spectrobesreforged/models/block/" + d.id() + ".json");
            boolean sand = d.host().equals("sandy") || d.host().equals("red_sandy");
            assertEquals(
                "minecraft:block/" + (sand ? "cube_bottom_top" : "cube_all"),
                model.get("parent").getAsString()
            );
            if (sand) {
                String base = d.host().equals("sandy") ? "sandstone" : "red_sandstone";
                assertEquals(
                    "minecraft:block/" + base + "_top",
                    model.getAsJsonObject("textures").get("top").getAsString()
                );
                assertEquals(
                    "minecraft:block/" + base + "_bottom",
                    model.getAsJsonObject("textures").get("bottom").getAsString()
                );
            }
            var hostTexture = model
                .getAsJsonObject("textures")
                .get(sand ? "side" : "all")
                .getAsString();
            assertTrue(hostTexture.startsWith("spectrobesreforged:block/"));
            try (
                var texture = getClass().getResourceAsStream(
                    "/assets/spectrobesreforged/textures/" + hostTexture.split(":")[1] + ".png"
                )
            ) {
                assertNotNull(texture);
            }
            var item = load("assets/spectrobesreforged/models/item/" + d.id() + ".json");
            assertEquals("spectrobesreforged:block/" + d.id(), item.get("parent").getAsString());
        }
    }

    @Test
    void allNewOresAreMineableWithIronAndIncludedInProgression() throws Exception {
        for (String path : new String[] {
            "data/minecraft/tags/block/mineable/pickaxe.json",
            "data/minecraft/tags/block/needs_iron_tool.json",
            "data/spectrobesreforged/tags/item/progression_items.json",
        }) {
            var entries = load(path).getAsJsonArray("values");
            Set<String> names = new HashSet<>();
            entries.forEach(v -> names.add(v.getAsString()));
            for (var d : ExcavationDeposits.all()) assertTrue(names.contains("spectrobesreforged:" + d.id()), d.id());
        }
    }

    @Test
    void retiredDepositsAliasToExistingNaturalContent() throws Exception {
        assertEquals(24, ExcavationDeposits.RETIRED_BLOCKS.size());
        assertEquals(24, ExcavationDeposits.RETIRED_RAWS.size());
        for (var entry : ExcavationDeposits.RETIRED_BLOCKS.entrySet()) {
            load("assets/spectrobesreforged/blockstates/" + entry.getValue() + ".json");
            assertNull(getClass().getResource("/assets/spectrobesreforged/blockstates/" + entry.getKey() + ".json"));
            assertTrue(ExcavationDeposits.find(entry.getKey()).isEmpty(), entry.getKey());
        }
        for (var entry : ExcavationDeposits.RETIRED_RAWS.entrySet()) {
            load("assets/spectrobesreforged/models/item/" + entry.getValue() + ".json");
            assertNull(getClass().getResource("/assets/spectrobesreforged/models/item/" + entry.getKey() + ".json"));
        }
    }

    @Test
    void patchesUseSurfacePlacementAndStrictBiomeFamilies() throws Exception {
        for (var d : ExcavationDeposits.all()) {
            var placed = load("data/spectrobesreforged/worldgen/placed_feature/" + d.id() + ".json");
            var modifiers = placed.getAsJsonArray("placement");
            assertEquals("WORLD_SURFACE_WG", modifiers.get(2).getAsJsonObject().get("heightmap").getAsString());
            assertEquals("minecraft:biome", modifiers.get(3).getAsJsonObject().get("type").getAsString());
        }
        var desert = load("data/spectrobesreforged/tags/worldgen/biome/excavation/sandy.json").getAsJsonArray("values");
        assertEquals(1, desert.size());
        assertEquals("minecraft:desert", desert.get(0).getAsString());
        var red = load("data/spectrobesreforged/tags/worldgen/biome/excavation/red_sandy.json").getAsJsonArray(
            "values"
        );
        assertEquals(
            Set.of("minecraft:badlands", "minecraft:wooded_badlands", "minecraft:eroded_badlands"),
            new HashSet<>(red.asList().stream().map(JsonElement::getAsString).toList())
        );
        var mud = load("data/spectrobesreforged/tags/worldgen/biome/excavation/muddy.json").getAsJsonArray("values");
        assertEquals(
            Set.of("minecraft:swamp", "minecraft:mangrove_swamp"),
            new HashSet<>(mud.asList().stream().map(JsonElement::getAsString).toList())
        );
        var frozen = load("data/spectrobesreforged/tags/worldgen/biome/excavation/frozen.json").getAsJsonArray(
            "values"
        );
        assertFalse(
            frozen
                .asList()
                .stream()
                .anyMatch(v -> v.getAsString().equals("minecraft:taiga"))
        );
    }

    @Test
    void patchesCannotReplaceAirFluidsOtherOresOrWood() throws Exception {
        var targets = load("data/spectrobesreforged/tags/block/excavation_patch_replaceable.json").getAsJsonArray(
            "values"
        );
        for (var entry : targets) {
            String id = entry.getAsString();
            assertFalse(id.contains("ore") || id.contains("log") || id.contains("planks"));
            assertFalse(
                Set.of(
                    "minecraft:air",
                    "minecraft:water",
                    "minecraft:lava",
                    "minecraft:chest",
                    "minecraft:stone_bricks"
                ).contains(id)
            );
        }
    }
}
