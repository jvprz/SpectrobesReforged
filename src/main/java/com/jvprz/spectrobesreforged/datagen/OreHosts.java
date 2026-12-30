package com.jvprz.spectrobesreforged.datagen;

import com.jvprz.spectrobesreforged.common.content.item.data.ExcavationSite;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationProfile;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;

/** The rock an ore sits in: its raw item prefix, the site it records and how its block looks. */
enum OreHosts {
    STONE("", ExcavationPuzzle.ROCK, ExcavationProfile.STONE),
    DEEPSLATE("", ExcavationPuzzle.ROCK, ExcavationProfile.DEEPSLATE),
    FROZEN("ice_", ExcavationPuzzle.ICE, ExcavationProfile.STONE),
    SANDY("sand_", ExcavationPuzzle.SAND, ExcavationProfile.SANDSTONE),
    RED_SANDY("red_sand_", ExcavationPuzzle.SAND, ExcavationProfile.RED_SANDSTONE),
    MUDDY("mud_", ExcavationPuzzle.MUD, ExcavationProfile.CLAY);

    final String rawPrefix;
    final ExcavationSite site;

    OreHosts(String rawPrefix, int terrain, int rock) {
        this.rawPrefix = rawPrefix;
        this.site = new ExcavationSite(terrain, rock);
    }

    /** The host named at the start of a block id, such as {@code red_sandy_coronium_ore}. */
    static OreHosts of(String blockId) {
        for (var host : new OreHosts[] { RED_SANDY, SANDY, FROZEN, MUDDY, DEEPSLATE })
            if (blockId.startsWith(host.name().toLowerCase(java.util.Locale.ROOT) + "_")) return host;
        return STONE;
    }

    /** Sandstone hosts keep their vanilla top and bottom; the rest are the same on every side. */
    String sandstone() {
        return switch (this) {
            case SANDY -> "sandstone";
            case RED_SANDY -> "red_sandstone";
            default -> null;
        };
    }
}
