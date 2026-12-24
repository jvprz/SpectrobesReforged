package com.jvprz.spectrobesreforged.common.feature.excavation;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Which species a fossil turns out to be. Species that need more minerals to evolve are rarer, and the deeper a
 * fossil was buried the better the odds of a rare one: near the surface it is almost always a common species.
 */
public final class FossilRarity {

    private FossilRarity() {}

    public enum Tier {
        /** 3 or 4 evolution minerals. */
        COMMON,
        /** 5 evolution minerals. */
        UNCOMMON,
        /** 6 or more evolution minerals. */
        RARE;

        public static Tier of(int evolutionMinerals) {
            return evolutionMinerals >= 6 ? RARE : evolutionMinerals == 5 ? UNCOMMON : COMMON;
        }
    }

    public enum Depth {
        /** Up to {@link #SHALLOW_LIMIT} blocks under the surface. */
        SHALLOW,
        MIDDLE,
        /** Below Y 0 (deepslate) or more than {@link #DEEP_LIMIT} blocks under the surface. */
        DEEP;

        public static final int SHALLOW_LIMIT = 12, DEEP_LIMIT = 48;

        public static Depth of(int y, int surfaceY) {
            int below = surfaceY - y;
            if (y < 0 || below > DEEP_LIMIT) return DEEP;
            return below <= SHALLOW_LIMIT ? SHALLOW : MIDDLE;
        }
    }

    /** Relative chance of one species of {@code tier} at {@code depth}. */
    public static double weight(Tier tier, Depth depth) {
        return switch (depth) {
            case SHALLOW -> switch (tier) {
                case COMMON -> 10;
                case UNCOMMON -> 3;
                case RARE -> 0.5;
            };
            case MIDDLE -> switch (tier) {
                case COMMON -> 10;
                case UNCOMMON -> 5;
                case RARE -> 1.5;
            };
            case DEEP -> switch (tier) {
                case COMMON -> 8;
                case UNCOMMON -> 6;
                case RARE -> 3;
            };
        };
    }

    public static Tier tier(String species) {
        var definition = SpectrobeSpeciesRegistry.getByKey(species);
        return Tier.of(definition == null ? 0 : definition.evolution().mineralsRequired());
    }

    /** How much likelier a species is in one of its favorite biomes. */
    public static final double FAVORITE_BIOME = 3;

    private static double weight(String key, ToIntFunction<String> evolutionMinerals, Predicate<String> favorite, Depth depth) {
        return weight(Tier.of(evolutionMinerals.applyAsInt(key)), depth) * (favorite.test(key) ? FAVORITE_BIOME : 1);
    }

    public static String pick(List<String> candidates, ToIntFunction<String> evolutionMinerals, Depth depth, double roll) {
        return pick(candidates, evolutionMinerals, key -> false, depth, roll);
    }

    /**
     * Picks one of {@code candidates}; {@code roll} is uniform in [0, 1). Unknown species count as common, and
     * species for which {@code favorite} holds (the dig site is one of their favorite biomes) weigh
     * {@link #FAVORITE_BIOME} times more. Returns an empty string when there is nothing to pick.
     */
    public static String pick(
        List<String> candidates,
        ToIntFunction<String> evolutionMinerals,
        Predicate<String> favorite,
        Depth depth,
        double roll
    ) {
        if (candidates.isEmpty()) return "";
        double total = 0;
        for (var key : candidates) total += weight(key, evolutionMinerals, favorite, depth);
        double target = roll * total;
        for (var key : candidates) {
            target -= weight(key, evolutionMinerals, favorite, depth);
            if (target < 0) return key;
        }
        return candidates.getLast();
    }

    public static double chance(String species, List<String> candidates, ToIntFunction<String> evolutionMinerals, Depth depth) {
        return chance(species, candidates, evolutionMinerals, key -> false, depth);
    }

    /** Chance of {@code species} among {@code candidates}, for documentation and tests. */
    public static double chance(
        String species,
        List<String> candidates,
        ToIntFunction<String> evolutionMinerals,
        Predicate<String> favorite,
        Depth depth
    ) {
        double total = 0;
        for (var key : candidates) total += weight(key, evolutionMinerals, favorite, depth);
        return candidates.contains(species) ? weight(species, evolutionMinerals, favorite, depth) / total : 0;
    }

    /** Whether {@code biome} (an id such as {@code minecraft:desert}) is one of the species' favorites. */
    public static boolean favors(String species, String biome) {
        var definition = SpectrobeSpeciesRegistry.getByKey(species);
        return definition != null && definition.favoriteBiomes().contains(biome);
    }

    public static int evolutionMinerals(String species) {
        var definition = SpectrobeSpeciesRegistry.getByKey(species);
        return definition == null ? 0 : definition.evolution().mineralsRequired();
    }
}
