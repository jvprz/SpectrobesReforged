package com.jvprz.spectrobesreforged.common.feature.spectrobe.animation;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CompanionAnimationResourcesTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/spectrobesreforged");

    private static JsonObject json(Path file) throws Exception {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    @Test
    void contextualClipsBakeAndOnlyReferenceRealBones() throws Exception {
        for (String species : new String[] { "komainu", "spiko", "vilar", "segu", "inkana", "shakin", "zoza", "aoi", "bartor", "tenkro", "kubaku", "grilda", "masetto", "samukabu", "kasumi", "mossari", "harumi", "gejio", "danawa", "mesa" }) {
            var geometry = json(ASSETS.resolve("geo/entity/spectrobe/" + species + ".geo.json"))
                .getAsJsonArray("minecraft:geometry")
                .get(0)
                .getAsJsonObject();
            var names = new HashSet<String>();
            for (var bone : geometry.getAsJsonArray("bones"))
                names.add(bone.getAsJsonObject().get("name").getAsString());
            var clips = json(
                ASSETS.resolve("animations/entity/spectrobe/" + species + ".animation.json")
            ).getAsJsonObject("animations");
            var baked = software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter.GEO_GSON.fromJson(
                clips,
                software.bernie.geckolib.loading.object.BakedAnimations.class
            );
            assertTrue(
                baked
                    .animations()
                    .keySet()
                    .containsAll(
                        Set.of("komainu", "spiko").contains(species)
                            ? Set.of(
                                  "idle",
                                  "walk",
                                  "run",
                                  "sniff",
                                  "curious",
                                  "interested",
                                  "happy",
                                  "eat",
                                  "blink",
                                  "cry",
                                  "jump"
                              )
                            : Set.of("idle", "walk", "sniff", "curious", "interested", "carry", "happy", "eat")
                    ),
                species
            );
            if ("grilda".equals(species)) {
                assertTrue(names.containsAll(Set.of("headL", "headC", "headR", "tail", "tip", "item")));
                assertTrue(baked.animations().keySet().containsAll(Set.of("run", "jump", "blink")));
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("jawL", "jawC", "jawR")));
                assertTrue(clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet().containsAll(Set.of("eyesL", "eyes", "eyesR")));
            }
            if ("samukabu".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "hornL", "hornR", "bladeL", "bladeR", "fan")));
                assertFalse(names.contains("mouth"));
                assertEquals(Set.of("eyes"), clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet());
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("body", "bladeL", "bladeR")));
                assertTrue(clips.getAsJsonObject("walk").getAsJsonObject("bones").keySet().containsAll(Set.of("footLF", "footRF", "footLB", "footRB")));
            }
            if ("kasumi".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "earL", "earR", "armL", "armR", "cloud", "tail", "shardL", "shardR")));
                assertFalse(names.contains("mouth"));
                assertEquals(Set.of("eyes"), clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet());
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("body", "head", "armL", "armR")));
                assertTrue(clips.getAsJsonObject("walk").getAsJsonObject("bones").keySet().containsAll(Set.of("cloud", "tail", "shardL", "shardR")));
            }
            if ("mossari".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "antennaL", "antennaR", "armL", "armR", "legL", "legR", "footL", "footR")));
                assertFalse(names.contains("mouth"));
                assertEquals(Set.of("eyes"), clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet());
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("body", "head", "trunk", "bend", "tip")));
                assertTrue(clips.getAsJsonObject("walk").getAsJsonObject("bones").keySet().containsAll(Set.of("legL", "legR", "footL", "footR")));
            }
            if ("harumi".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "antennaL", "antennaR", "tail", "mouth", "clawL", "clawR", "armL", "armR")));
                var digging = clips.getAsJsonObject("sniff").getAsJsonObject("bones");
                assertNotEquals(digging.get("armL"), digging.get("armR"));
                assertEquals(Set.of("eyes"), clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet());
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("mouth", "clawL", "clawR", "armL", "armR")));
                assertTrue(clips.getAsJsonObject("sniff").getAsJsonObject("bones").keySet().containsAll(Set.of("clawL", "clawR", "armL", "armR")));
            }
            if ("gejio".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "sensorL", "sensorR", "tail", "mouth", "fingersL", "fingersR", "armL", "armR")));
                var scan = clips.getAsJsonObject("sniff").getAsJsonObject("bones");
                assertNotEquals(scan.get("sensorL"), scan.get("sensorR"));
                assertEquals(Set.of("eyes"), clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet());
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("mouth", "fingersL", "fingersR", "armL", "armR")));
                assertTrue(clips.getAsJsonObject("sniff").getAsJsonObject("bones").keySet().containsAll(Set.of("head", "focus", "gleamL", "gleamR", "pulse")));
            }
            if ("danawa".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "mouth", "head", "armL", "armR", "footL", "footR")));
                for (String action : Set.of("idle", "sniff", "happy")) {
                    var motion = clips.getAsJsonObject(action).getAsJsonObject("bones");
                    var turn = motion.getAsJsonObject("head").getAsJsonObject("rotation");
                    var left = motion.getAsJsonObject("armL").getAsJsonObject("rotation");
                    var right = motion.getAsJsonObject("armR").getAsJsonObject("rotation");
                    assertEquals(turn.keySet(), left.keySet());
                    assertEquals(turn.keySet(), right.keySet());
                    boolean braked = false;
                    for (String time : turn.keySet()) {
                        double z = right.getAsJsonArray(time).get(2).getAsDouble();
                        assertEquals(-z, left.getAsJsonArray(time).get(2).getAsDouble(), .001);
                        if (z > 73) {
                            assertEquals(-360, turn.getAsJsonArray(time).get(1).getAsDouble(), .001);
                            braked = true;
                        }
                    }
                    assertTrue(braked, action);
                }
            }
            if ("mesa".equals(species)) {
                assertTrue(names.containsAll(Set.of("body", "eyes", "mouth", "head", "frontL", "frontR", "backL", "backR", "tail")));
                for (String action : Set.of("walk", "run")) {
                    var motion = clips.getAsJsonObject(action).getAsJsonObject("bones");
                    var leg = motion.getAsJsonObject("frontL");
                    var turn = leg.getAsJsonObject("rotation");
                    var times = new java.util.ArrayList<>(turn.keySet());
                    assertTrue(turn.getAsJsonArray(times.get(0)).get(0).getAsDouble() < 0);
                    var heights = leg.getAsJsonObject("position");
                    assertTrue(heights.getAsJsonArray(times.get(times.size()*3/4)).get(1).getAsDouble()
                        > heights.getAsJsonArray(times.get(times.size()/4)).get(1).getAsDouble());
                }
            }
            if ("masetto".equals(species)) {
                // No mouth: the shoulders carry the crystals and the eyes sit on the shell.
                assertTrue(names.containsAll(Set.of("body", "eyes", "shoulderL", "shoulderR", "armL", "armR", "legL", "legR")));
                assertFalse(names.contains("mouth"));
                assertTrue(baked.animations().keySet().containsAll(Set.of("run", "jump", "blink")));
                assertEquals(Set.of("eyes"), clips.getAsJsonObject("blink").getAsJsonObject("bones").keySet());
                assertTrue(clips.getAsJsonObject("carry").getAsJsonObject("bones").keySet().containsAll(Set.of("armL", "armR")));
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("body", "armL", "armR")));
            }
            if ("kubaku".equals(species)) {
                assertTrue(names.containsAll(Set.of("orbit", "brush", "tuft", "disc", "seal", "item")));
                assertTrue(baked.animations().keySet().containsAll(Set.of("run", "jump")));
            }
            if ("tenkro".equals(species)) {
                assertTrue(names.containsAll(Set.of("crown", "wingL", "wingR", "mouth", "eyes", "item")));
                assertTrue(baked.animations().keySet().containsAll(Set.of("run", "jump", "blink")));
            }
            if ("bartor".equals(species)) {
                assertTrue(names.containsAll(Set.of("rotor", "mouth", "eyes", "item")));
                assertTrue(baked.animations().keySet().containsAll(Set.of("run", "jump", "blink")));
                for (var entry : clips.entrySet()) {
                    if ("blink".equals(entry.getKey())) continue;
                    assertTrue(entry.getValue().getAsJsonObject().getAsJsonObject("bones").has("rotor"));
                }
            }
            if ("aoi".equals(species)) {
                assertTrue(baked.animations().keySet().containsAll(Set.of("run", "jump", "blink")));
                assertTrue(names.contains("item"));
                assertTrue(clips.getAsJsonObject("eat").getAsJsonObject("bones").keySet().containsAll(Set.of("upper_bill", "mouth")));
            }
            for (var clip : clips.entrySet())
                assertTrue(
                    names.containsAll(clip.getValue().getAsJsonObject().getAsJsonObject("bones").keySet()),
                    species + ":" + clip.getKey()
                );
        }
    }

    @Test
    void shakinFinsInheritTheBodyAndItsAuthoredMeshIsPreserved() throws Exception {
        var now = json(ASSETS.resolve("geo/entity/spectrobe/shakin.geo.json"))
            .getAsJsonArray("minecraft:geometry")
            .get(0)
            .getAsJsonObject()
            .getAsJsonArray("bones");
        var before = json(Path.of("art/animation-pass/source/shakin.geo.json"))
            .getAsJsonArray("minecraft:geometry")
            .get(0)
            .getAsJsonObject()
            .getAsJsonArray("bones");
        for (var original : before) {
            var bone = original.getAsJsonObject();
            String name = bone.get("name").getAsString();
            var updated = now
                .asList()
                .stream()
                .map(JsonElement::getAsJsonObject)
                .filter(b -> b.get("name").getAsString().equals(name))
                .findFirst()
                .orElseThrow();
            assertEquals(updated.get("cubes"), bone.get("cubes"), "Geometry and UVs must stay unchanged");
            if (name.startsWith("leg_")) assertEquals("body", updated.get("parent").getAsString());
        }
    }

    @Test
    void aoiHoverAndFeatherPlanesMatchTheEditor() throws Exception {
        var clips = json(ASSETS.resolve("animations/entity/spectrobe/aoi.animation.json")).getAsJsonObject("animations");
        var baked = software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter.GEO_GSON.fromJson(
            clips, software.bernie.geckolib.loading.object.BakedAnimations.class
        );
        var chest = Arrays.stream(baked.animations().get("idle").boneAnimations())
            .filter(bone -> bone.boneName().equals("chest")).findFirst().orElseThrow();
        for (var frame : chest.rotationKeyFrames().xKeyframes()) {
            double pitch = Math.toDegrees(frame.endValue().get());
            assertTrue(pitch > 45 && pitch < 70, "Hover pitch " + pitch);
        }
        var bones = json(ASSETS.resolve("geo/entity/spectrobe/aoi.geo.json"))
            .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
        var planes = new HashSet<String>();
        for (var entry : bones) {
            var bone = entry.getAsJsonObject();
            for (var part : bone.getAsJsonArray("cubes")) {
                var cube = part.getAsJsonObject();
                if (cube.getAsJsonArray("size").get(1).getAsDouble() != 0) continue;
                assertEquals(Set.of("up"), cube.getAsJsonObject("uv").keySet());
                planes.add(bone.get("name").getAsString());
            }
        }
        assertEquals(Set.of("wingL", "wingR", "feathers"), planes);
    }
}
