package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import java.util.List;

/**
 * Bundled species that ship their own cry. Each registers the sound event {@code entity.<key>.cry};
 * a species JSON chooses which one it uses with {@code companion.cry}.
 */
public final class SpeciesCries {

    public static final List<String> KEYS = List.of(
        "aoi", "bartor", "danawa", "dongor", "gejio", "grilda", "harumi", "inkana", "kasumi", "komainu", "kubaku",
        "masetto", "mesa", "mossari", "nagu", "samukabu", "segu", "shakin", "spiko", "tenkro", "vilar", "zoza"
    );

    private SpeciesCries() {}
}
