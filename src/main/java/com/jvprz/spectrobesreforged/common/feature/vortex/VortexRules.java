package com.jvprz.spectrobesreforged.common.feature.vortex;

/** Shared encounter balance and climate fallback, independent of rendering and world loading. */
public final class VortexRules {

    private VortexRules() {}

    public static final int DISCOVERY_INTERVAL = 400;
    public static final int DISCOVERY_CHANCE = 2;
    public static final int SITE_ATTEMPTS = 6;
    public static final int MIN_SPAWN_DISTANCE = 26;
    public static final int MAX_SPAWN_DISTANCE = 36;
    public static final int PLAYER_EXCLUSION_RADIUS = 24;
    public static final int DISCOVERY_COOLDOWN = 1200;
    public static final int DETECTION_RADIUS = 40;
    public static final int RETENTION_RADIUS = 48;
    public static final int NEARBY_VORTEX_RADIUS = 96;
    public static final double CHASE_SPEED = 0.25;
    /** A vortex that has chased for this long gives up and dissipates. */
    public static final int CHASE_GIVE_UP_TICKS = 600;
    public static final String NEXT_DISCOVERY = "SpectrobesNextVortexDiscovery";

    public static String krawl(boolean hot, boolean temperate, boolean cold, float temperature) {
        if (hot) return "blovant";
        if (temperate) return "viblova";
        if (cold) return "blova";
        return temperature >= 1.0F ? "blovant" : temperature < 0.2F ? "blova" : "viblova";
    }

    public static boolean supported(String key) {
        return "blovant".equals(key) || "viblova".equals(key) || "blova".equals(key);
    }

    public static String element(String key) {
        return "blovant".equals(key) ? "corona" : "viblova".equals(key) ? "aurora" : "flash";
    }

    /** A Krawl that may join a vortex wave; {@code special} marks ranged, bomb and spore attackers. */
    public record Candidate(String key, String family, String element, boolean special) {}

    /** One player's wave: a bigger, stronger leader and its two followers, all of one family. */
    public record Wave(String leader, java.util.List<String> followers) {
        public java.util.List<String> all() {
            var result = new java.util.ArrayList<String>();
            result.add(leader);
            result.addAll(followers);
            return result;
        }
    }

    /** A family needs at least this many species to fill a vortex wave on its own. */
    public static final int FAMILY_SIZE = 3;

    /**
     * Rolls one player's wave. A family with at least {@link #FAMILY_SIZE} species is chosen at random; its leader
     * leans to the vortex's property (the biome) when the family has a member of it, and two followers of the same
     * family join it. To keep the fight fair a wave holds at most one special attacker and at most two of the same
     * species. {@code roll} returns a number from 0 to bound - 1.
     */
    public static Wave wave(String climate, java.util.List<Candidate> all, java.util.function.IntUnaryOperator roll) {
        var families = all.stream().map(Candidate::family).distinct()
            .filter(f -> all.stream().filter(c -> c.family().equals(f)).count() >= FAMILY_SIZE)
            .sorted().toList();
        if (families.isEmpty()) return new Wave(climate, java.util.List.of(climate, climate));
        String family = families.get(roll.applyAsInt(families.size()));
        var members = all.stream().filter(c -> c.family().equals(family)).toList();
        String element = element(climate);
        var local = members.stream().filter(c -> c.element().equals(element)).toList();
        var leader = pick(local.isEmpty() ? members : local, roll);
        var chosen = new java.util.ArrayList<Candidate>(java.util.List.of(leader));
        while (chosen.size() < FAMILY_SIZE) {
            boolean specialTaken = chosen.stream().anyMatch(Candidate::special);
            var allowed = members.stream()
                .filter(c -> !(specialTaken && c.special()))
                .filter(c -> chosen.stream().filter(x -> x.key().equals(c.key())).count() < 2)
                .toList();
            chosen.add(pick(allowed.isEmpty() ? members : allowed, roll));
        }
        return new Wave(leader.key(), chosen.subList(1, chosen.size()).stream().map(Candidate::key).toList());
    }

    private static Candidate pick(java.util.List<Candidate> from, java.util.function.IntUnaryOperator roll) {
        return from.get(roll.applyAsInt(from.size()));
    }
}
