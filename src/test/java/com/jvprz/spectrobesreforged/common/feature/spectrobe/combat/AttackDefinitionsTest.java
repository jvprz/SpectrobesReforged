package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpeciesCombat;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.loader.SpectrobeSpeciesLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The shipped attack files parse, every fighting species points at real attacks, and their clips exist. */
class AttackDefinitionsTest {

    private static final Path DATA = Path.of("src/main/resources/data/spectrobesreforged");
    private static final Path ANIMATIONS = Path.of("src/main/resources/assets/spectrobesreforged/animations/entity/spectrobe");

    @AfterEach
    void reset() {
        Attacks.replace(Map.of());
    }

    private static Map<String, AttackDefinition> shippedAttacks() throws IOException {
        Map<String, AttackDefinition> attacks = new HashMap<>();
        try (var files = Files.list(DATA.resolve("attacks"))) {
            for (var file : files.toList()) {
                var name = file.getFileName().toString().replace(".json", "");
                attacks.put(name, Attacks.parse(JsonParser.parseString(Files.readString(file))));
            }
        }
        return attacks;
    }

    @Test
    void everyShippedAttackParses() throws IOException {
        var attacks = shippedAttacks();
        assertTrue(attacks.keySet().containsAll(Set.of(SpeciesCombat.DEFAULT.basic(), SpeciesCombat.DEFAULT.ability())));
        for (var attack : attacks.values()) assertTrue(attack.animationEnd() <= attack.ticks());
    }

    @Test
    void fightingSpeciesUseRealAttacksAndAnimations() throws IOException {
        var attacks = shippedAttacks();
        int fighters = 0;
        try (var files = Files.list(DATA.resolve("entity/spectrobe"))) {
            for (var file : files.toList()) {
                var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (!json.has("combat")) continue;
                fighters++;
                var species = SpectrobeSpeciesLoader.parse(json);
                var combat = species.combat();
                var clips = clips(species.key());
                for (var name : new String[] { combat.basic(), combat.ability() }) {
                    var attack = attacks.get(name);
                    assertNotNull(attack, species.key() + " uses unknown attack " + name);
                    assertTrue(clips.contains(attack.animation()), species.key() + " has no clip " + attack.animation());
                    if (attack.chargeAnimation() != null) assertTrue(clips.contains(attack.chargeAnimation()));
                }
            }
        }
        assertTrue(fighters >= 4);
    }

    @Test
    void profilesSurviveTheTripToTheClient() throws IOException {
        Attacks.replace(shippedAttacks());
        var profile = Attacks.resolve(new SpeciesCombat(1.4F, 2F, 1F, "pounce_bite", "chawjaw"));
        var gson = new Gson();
        var copy = gson.fromJson(gson.toJson(profile), CombatProfile.class);
        assertEquals(profile.width(), copy.width());
        assertEquals("chawjaw", copy.ability().animation());
        assertEquals("charge", copy.ability().chargeAnimation());
        assertEquals(22, copy.ability().bite().tick());
        assertEquals(.05F, copy.ability().bursts().get(0).shrink(), 1e-6);
    }

    @Test
    void missingAttacksFallBackToTheDefaults() throws IOException {
        Attacks.replace(shippedAttacks());
        var profile = Attacks.resolve(new SpeciesCombat(1F, 1F, 1F, "nope", "nope_either"));
        assertSame(Attacks.get("basic_strike"), profile.basic());
        assertSame(Attacks.get("basic_smash"), profile.ability());
        Attacks.replace(Map.of());
        assertSame(Attacks.BUILT_IN_BASIC, Attacks.fallback().basic());
    }

    @Test
    void anAttackWithoutItsMoveBlockIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Attacks.parse(JsonParser.parseString(
            "{\"move\":\"dash\",\"reach\":3,\"ticks\":20}")));
        assertThrows(IllegalArgumentException.class, () -> Attacks.parse(JsonParser.parseString(
            "{\"move\":\"teleport\",\"reach\":3,\"ticks\":20}")));
    }

    private static Set<String> clips(String species) throws IOException {
        var json = JsonParser.parseString(Files.readString(ANIMATIONS.resolve(species + ".animation.json"))).getAsJsonObject();
        return ((JsonObject) json.get("animations")).keySet();
    }
}
