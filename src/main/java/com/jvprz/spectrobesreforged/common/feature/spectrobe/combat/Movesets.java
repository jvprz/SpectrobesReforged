package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import java.util.Map;

/**
 * Every fighting species' moves. Shared by server and client (the client needs the size and animations), so it
 * lives in code rather than in data. A species missing here fights with {@link BasicMoveset}; to give a new
 * Adult unique attacks, write its Moveset and add it to {@link #BY_SPECIES}.
 */
public final class Movesets {

    private static final Map<String, Moveset> BY_SPECIES = Map.of(
        "spikan", new SpikanMoveset(),
        "zozane", new ZozaneMoveset(),
        "shakor", new ShakorMoveset(),
        "komanoto", new KomanotoMoveset()
    );

    private static final Moveset FALLBACK = new BasicMoveset(1F, 1.6F);

    private Movesets() {}

    public static Moveset of(String species) {
        return BY_SPECIES.getOrDefault(species, FALLBACK);
    }

    /** Whether this species has its own moves rather than the fallback. */
    public static boolean unique(String species) {
        return BY_SPECIES.containsKey(species);
    }
}
