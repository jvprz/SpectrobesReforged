package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.CompanionProfile.Rig;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.loader.SpectrobeSpeciesLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;

/**
 * The companion rules used to be hard-coded per species in Java. These tests pin the shipped JSON
 * to exactly those old values, so moving them into data changed no behavior.
 */
class CompanionProfileTest {

    private static final Path SPECIES = Path.of("src/main/resources/data/spectrobesreforged/entity/spectrobe");

    static Map<String, CompanionProfile> shipped() throws Exception {
        var result = new TreeMap<String, CompanionProfile>();
        try (var files = Files.list(SPECIES)) {
            for (var file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                var species = SpectrobeSpeciesLoader.parse(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
                result.put(species.key(), species.companion());
            }
        }
        return result;
    }

    // --- The previous hard-coded tables, kept here as the reference. ---

    private static Rig legacyRig(String k) {
        if (Set.of("komainu", "spiko", "nagu", "dongor").contains(k)) return Rig.DETAILED;
        if (Set.of("shakin", "segu", "inkana", "aoi", "bartor", "tenkro", "kubaku", "grilda", "masetto", "samukabu", "kasumi", "mossari", "harumi", "gejio", "danawa", "mesa").contains(k))
            return Rig.EXTENDED;
        if (Set.of("vilar", "zoza").contains(k)) return Rig.EXPRESSIVE; // only non-extended members of EXPRESSIVE matter
        return Rig.BASIC;
    }

    private static int legacyReaction(String k, boolean eating) {
        return switch (k) {
            case "nagu", "zoza" -> eating ? 29 : 33;
            case "shakin", "segu", "inkana", "aoi", "bartor", "tenkro", "kubaku", "grilda", "masetto", "samukabu", "kasumi", "mossari", "harumi", "gejio", "danawa", "mesa" -> 29;
            case "komainu", "spiko", "dongor", "vilar" -> eating ? 29 : 25;
            default -> eating ? 24 : 20;
        };
    }

    private static double[] legacyTemperament(String k) {
        return switch (k) {
            case "aoi" -> new double[] { 1.12, 150, 115 };
            case "komainu" -> new double[] { 1.08, 150, 110 };
            case "spiko" -> new double[] { .90, 250, 200 };
            case "segu" -> new double[] { .82, 290, 250 };
            case "vilar" -> new double[] { 1.0, 190, 150 };
            case "inkana" -> new double[] { .94, 230, 190 };
            case "shakin", "zoza" -> new double[] { 1.04, 180, 140 };
            default -> new double[] { 1.0, 220, 170 };
        };
    }

    private static String legacyBone(String k) {
        return switch (k) {
            case "komainu", "spiko", "nagu", "dongor", "aoi", "bartor", "tenkro", "kubaku", "grilda" -> "item";
            case "vilar", "zoza" -> "head";
            case "mossari" -> "tip";
            default -> "body";
        };
    }

    /** {@code null} means the carry bone's pivot. */
    private static float[] legacyPoint(String k) {
        return switch (k) {
            case "komainu", "spiko", "nagu", "dongor", "aoi", "bartor", "tenkro", "kubaku", "grilda" -> null;
            case "vilar" -> new float[] { 0, 16, -10.2F };
            case "zoza" -> new float[] { 0, 4.5F, -7.6F };
            case "segu" -> new float[] { 0, 6, -5.4F };
            case "inkana" -> new float[] { 0, 15, -5.8F };
            case "shakin" -> new float[] { 6, 9.5F, -1.5F };
            case "samukabu" -> new float[] { 0, 3.8F, -8.5F };
            case "kasumi" -> new float[] { 0, 7.5F, -7.5F };
            case "mossari" -> new float[] { 0, 5.9F, -15.5F };
            case "harumi" -> new float[] { 0, 6.3F, -9F };
            case "gejio" -> new float[] { 0, 8F, -7.3F };
            case "danawa" -> new float[] { 0, 12F, -7.5F };
            case "mesa" -> new float[] { 0, 11F, -14F };
            case "masetto" -> new float[] { 0, 5, -6.5F };
            default -> new float[] { 0, 6, -4 };
        };
    }

    private static float[] legacyHeadAnchor(String k) {
        return switch (k) {
            case "komainu" -> new float[] { 0, 10, -3 };
            case "spiko" -> new float[] { 0, 5, -4 };
            case "vilar" -> new float[] { 0, 15, -7 };
            default -> null;
        };
    }

    @Test
    void shippedProfilesReproduceTheFormerHardCodedRules() throws Exception {
        var profiles = new java.util.HashMap<>(shipped());
        assertNotNull(profiles.remove("spikan"));
        assertNotNull(profiles.remove("zozane"));
        assertNotNull(profiles.remove("shakor"));
        assertNotNull(profiles.remove("komanoto"));
        assertEquals(22, profiles.size());
        profiles.forEach((k, p) -> {
            assertEquals(legacyRig(k), p.rig(), k);
            assertEquals(legacyReaction(k, false), p.reactionTicks(false), k + " happy");
            assertEquals(legacyReaction(k, true), p.reactionTicks(true), k + " eat");
            var t = legacyTemperament(k);
            assertEquals(t[0], p.temperament().pace(), 1e-9, k);
            assertEquals((int) t[1], p.temperament().curiosityInterval(), k);
            assertEquals((int) t[2], p.temperament().strollInterval(), k);
            assertEquals(k, p.cry(), k + " names its own cry");
            assertEquals("spiko".equals(k) ? .84 : 1, p.voiceSpeed(), 1e-9, k);
            assertEquals(p.rig().detailed() && !"dongor".equals(k), p.holdInterest(), k);
            assertEquals(legacyBone(k), p.carryBone(), k);
            assertArrayEquals(legacyPoint(k), p.carryPoint(), k);
            assertEquals("spiko".equals(k) ? 1 : 0, p.carryLift(), 1e-6, k);
            assertEquals("spiko".equals(k) ? Float.valueOf(-11.25F) : null, p.carryMouthAngle(), k);
            assertArrayEquals(legacyHeadAnchor(k), p.headAnchor(), k);
        });
    }

    @Test
    void speciesWithoutACompanionBlockUseTheDefaults() {
        var profile = CompanionProfile.parse(null);
        assertSame(CompanionProfile.DEFAULT, profile);
        assertEquals(Rig.BASIC, profile.rig());
        assertEquals("body", profile.carryBone());
        assertArrayEquals(new float[] { 0, 6, -4 }, profile.carryPoint());
        var partial = CompanionProfile.parse(JsonParser.parseString("{\"rig\":\"detailed\"}").getAsJsonObject());
        assertTrue(partial.holdInterest(), "Detailed rigs hold interest unless told otherwise");
        assertEquals(20, partial.reactionTicks(false));
    }

    @Test
    void invalidDataIsRejectedOrClamped() {
        assertThrows(IllegalArgumentException.class, () -> CompanionProfile.parse(
            JsonParser.parseString("{\"carry\":{\"point\":\"mouth\"}}").getAsJsonObject()));
        assertThrows(IllegalArgumentException.class, () -> CompanionProfile.parse(
            JsonParser.parseString("{\"rig\":\"giant\"}").getAsJsonObject()));
        var clamped = CompanionProfile.parse(JsonParser.parseString(
            "{\"voice_speed\":99,\"cry\":\"../evil\",\"temperament\":{\"pace\":50}}").getAsJsonObject());
        assertEquals(4, clamped.voiceSpeed());
        assertEquals("komainu", clamped.cry());
        assertEquals(2, clamped.temperament().pace());
    }

    @Test
    void profilesSurviveTheGameDataJsonSync() throws Exception {
        var gson = new Gson();
        for (var profile : shipped().values()) {
            var copy = gson.fromJson(gson.toJson(profile), CompanionProfile.class);
            assertEquals(profile.rig(), copy.rig());
            assertEquals(profile.temperament(), copy.temperament());
            assertArrayEquals(profile.carryPoint(), copy.carryPoint());
            assertArrayEquals(profile.headAnchor(), copy.headAnchor());
            assertEquals(profile.carryMouthAngle(), copy.carryMouthAngle());
            assertEquals(profile.hover(), copy.hover());
        }
    }

    @Test
    void everyShippedCryHasASoundEventWithThreeTakes() throws Exception {
        var sounds = JsonParser.parseString(
            Files.readString(Path.of("src/main/resources/assets/spectrobesreforged/sounds.json"))
        ).getAsJsonObject();
        for (var entry : shipped().entrySet()) {
            String cry = entry.getValue().cry();
            var event = sounds.getAsJsonObject("entity." + cry + ".cry");
            assertNotNull(event, entry.getKey() + " cry event");
            var takes = event.getAsJsonArray("sounds");
            assertEquals(3, takes.size(), cry);
            for (var take : takes) {
                String name = take.getAsJsonObject().get("name").getAsString().split(":")[1];
                assertTrue(
                    Files.isRegularFile(Path.of("src/main/resources/assets/spectrobesreforged/sounds/" + name + ".ogg")),
                    name
                );
            }
            assertTrue(
                SpeciesCries.KEYS.contains(cry),
                cry + " is registered as a sound event"
            );
        }
    }

    @Test
    void onlyAoiKubakuAndShakinHoverAndOnlyALittle() throws Exception {
        for (var entry : shipped().entrySet()) {
            var hover = entry.getValue().hover();
            boolean flyer = java.util.Set.of("aoi", "kubaku", "shakin", "kasumi").contains(entry.getKey());
            assertEquals(flyer, hover != null, entry.getKey());
            if (hover != null) assertTrue(hover.min() >= .5 && hover.max() <= 2.5 && hover.max() > hover.min(), entry.getKey());
        }
        var wild = CompanionProfile.parse(JsonParser.parseString("{\"hover\":{\"min\":-4,\"max\":40}}").getAsJsonObject());
        assertEquals(.3, wild.hover().min(), 1e-9);
        assertEquals(CompanionProfile.Hover.LIMIT, wild.hover().max(), 1e-9);
        assertNull(CompanionProfile.DEFAULT.hover());
    }
}
