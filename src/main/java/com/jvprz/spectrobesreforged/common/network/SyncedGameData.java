package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.common.feature.krawl.data.KrawlDefinition;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.CompanionProfile;
import java.util.*;

/** Client-side cache with no client-only types; isolated from integrated/dedicated server registries. */
public final class SyncedGameData {

    private SyncedGameData() {}

    private record State(
        Map<String, Integer> ranges,
        Map<String, KrawlDefinition> krawl,
        Map<String, S2CGameData.EvolutionRequirements> evolution,
        Map<String, CompanionProfile> companions,
        Map<String, S2CGameData.IndexEntry> index
    ) {}

    private static volatile State state = new State(Map.of(), Map.of(), Map.of(), Map.of(), Map.of());

    public static void apply(S2CGameData.Snapshot snapshot) {
        Map<String, KrawlDefinition> krawl = new HashMap<>();
        snapshot.krawl().forEach(def -> krawl.put(def.key(), def));
        state = new State(snapshot.ranges(), Map.copyOf(krawl), snapshot.evolution(), snapshot.companions(), snapshot.index());
    }

    public static int range(String species) {
        return state.ranges.getOrDefault(species, 0);
    }

    public static KrawlDefinition krawl(String key) {
        return state.krawl.getOrDefault(key, state.krawl.get("blova"));
    }

    public static S2CGameData.EvolutionRequirements evolution(String species) {
        return state.evolution.get(species);
    }

    /** The companion profile the server sent for this species, or the defaults. */
    public static CompanionProfile companion(String species) {
        return state.companions.getOrDefault(species, CompanionProfile.DEFAULT);
    }

    /** Every species the server knows, with its number and element, for the Prizmod index. */
    /** The playable Adult this Child species evolves into, or null while its line is not playable yet. */
    public static String playableAdult(String species) {
        var line = state.index.get(species);
        return line != null && !line.adult().isEmpty() && state.ranges.containsKey(line.adult()) ? line.adult() : null;
    }

    public static Map<String, S2CGameData.IndexEntry> index() {
        return state.index;
    }

    public static void clear() {
        state = new State(Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
    }
}
