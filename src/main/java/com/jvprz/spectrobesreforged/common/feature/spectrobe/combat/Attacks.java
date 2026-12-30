package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpeciesCombat;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every Spectrobe attack loaded from {@code data/<namespace>/attacks}, and each species' fighting profile built from
 * them. The server reads its own registries; a client reads what the server sent (see {@link #of}).
 */
public final class Attacks {

    private static final Gson GSON = new Gson();

    private static volatile Map<String, AttackDefinition> attacks = Map.of();
    private static final Map<String, CombatProfile> PROFILES = new ConcurrentHashMap<>();

    /** Used only if the attack files themselves are missing, so a fighter can still swing. */
    static final AttackDefinition BUILT_IN_BASIC = new AttackDefinition("strike", 2.2, 16, null, 0, null, 1F, null,
        List.of(new AttackDefinition.Sound(3, "spectrobe.swing", .7F, 1.1F, 0, 0)), null, null, null, null, null, null,
        new AttackDefinition.Area(8, 1.2, false), null);
    static final AttackDefinition BUILT_IN_ABILITY = new AttackDefinition("strike", 2.6, 24, null, 0, null, 1.8F, null,
        List.of(new AttackDefinition.Sound(5, "spectrobe.swing", 1F, .8F, 0, 0), new AttackDefinition.Sound(12, "spectrobe.smash", 1F, 1.1F, 0, 0)),
        null, null, null, null, null, null, new AttackDefinition.Area(12, 2.5, true), null);

    private Attacks() {}

    /** Reads one attack file. Shared with tests so they read the shipped JSON exactly like the game. */
    public static AttackDefinition parse(JsonElement json) {
        AttackDefinition attack;
        try {
            attack = GSON.fromJson(json, AttackDefinition.class);
        } catch (RuntimeException e) {
            // Gson wraps the record's own validation error; report that one.
            if (e.getCause() instanceof IllegalArgumentException invalid) throw invalid;
            throw e;
        }
        if (attack == null) throw new IllegalArgumentException("Empty attack file");
        return attack;
    }

    public static void replace(Map<String, AttackDefinition> loaded) {
        attacks = Map.copyOf(loaded);
        invalidate();
    }

    /** Forgets the built profiles; called whenever species or attacks reload. */
    public static void invalidate() {
        PROFILES.clear();
    }

    public static AttackDefinition get(String name) {
        return attacks.get(name);
    }

    public static Map<String, AttackDefinition> all() {
        return attacks;
    }

    /** The fighting profile of a species from the server's own data; species without one use the defaults. */
    public static CombatProfile profile(String species) {
        return PROFILES.computeIfAbsent(species == null ? "" : species, key -> {
            var data = SpectrobeSpeciesRegistry.getByKey(key);
            return resolve(data == null ? SpeciesCombat.DEFAULT : data.combat());
        });
    }

    /** Builds a profile from a combat block, falling back to the default attacks when one is missing. */
    public static CombatProfile resolve(SpeciesCombat combat) {
        return new CombatProfile(combat.width(), combat.height(), combat.scale(),
            find(combat.basic(), SpeciesCombat.DEFAULT.basic(), BUILT_IN_BASIC),
            find(combat.ability(), SpeciesCombat.DEFAULT.ability(), BUILT_IN_ABILITY));
    }

    private static AttackDefinition find(String name, String fallback, AttackDefinition builtIn) {
        var attack = attacks.get(name);
        if (attack != null) return attack;
        if (!attacks.isEmpty()) SpectrobesReforged.LOGGER.warn("Unknown Spectrobe attack '{}', using '{}'", name, fallback);
        attack = attacks.get(fallback);
        return attack != null ? attack : builtIn;
    }

    /** The profile this fighter uses on its side: the server's data, or what the server sent to this client. */
    public static CombatProfile of(SpectrobeEntity mob) {
        return mob.level().isClientSide ? SyncedGameData.combat(mob.getSpeciesKey()) : profile(mob.getSpeciesKey());
    }

    /** The default profile, for species the server sent nothing about. */
    public static CombatProfile fallback() {
        return resolve(SpeciesCombat.DEFAULT);
    }
}
