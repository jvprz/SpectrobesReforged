package com.jvprz.spectrobesreforged.common.feature.cube;

import java.util.Locale;
import net.minecraft.world.item.Rarity;

/**
 * The twenty prism cubes. Placed, each one works like a beacon: every player within {@link #RADIUS} blocks gets its
 * effect. The category sets how hard the cube is to get, and the source says where Chapter 1 hands it out.
 * Delta and Zeta belong to evolution, so they stay dormant and out of the creative tab until a later chapter.
 */
public enum PrismCube {
    ALPHA(Category.RARE, "awakened"),
    BETA(Category.RARE, "feed"),
    GAMMA(Category.RARE, "spectrobe_level_10"),
    DELTA(Category.DORMANT, null),
    EPSILON(Category.RARE, "chroma"),
    ZETA(Category.DORMANT, null),
    ETA(Category.COMMON, null),
    THETA(Category.COMMON, null),
    IOTA(Category.EPIC, "colors"),
    KAPPA(Category.RARE, "scan"),
    LAMBDA(Category.EPIC, "properties"),
    MU(Category.COMMON, null),
    NU(Category.RARE, "spectrobe_level_25"),
    XI(Category.COMMON, null),
    OMICRON(Category.COMMON, null),
    PI(Category.EPIC, "meteor_crater"),
    RHO(Category.EPIC, "excavation_perfect"),
    SIGMA(Category.RARE, "multiplayer_trade"),
    TAU(Category.EPIC, "multiplayer_excavation"),
    UPSILON(Category.EPIC, "collection");

    /** Reach of a placed cube, in blocks, on every axis. */
    public static final int RADIUS = 16;
    /** How often a cube refreshes its effect, and how long each refresh lasts (ticks). */
    public static final int PULSE_TICKS = 80, EFFECT_TICKS = 260;

    public enum Category {
        COMMON(Rarity.UNCOMMON),
        RARE(Rarity.RARE),
        EPIC(Rarity.EPIC),
        DORMANT(Rarity.COMMON);

        public final Rarity rarity;

        Category(Rarity rarity) {
            this.rarity = rarity;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Category category;
    /** Advancement (in this mod) that grants the cube once, or {@code null} for chest loot and dormant cubes. */
    public final String advancement;

    PrismCube(Category category, String advancement) {
        this.category = category;
        this.advancement = advancement;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Block and item id, e.g. {@code cube_alpha}. */
    public String id() {
        return "cube_" + key();
    }

    /** Whether Chapter 1 can hand this cube out (and so whether it shows in the creative tab). */
    public boolean obtainable() {
        return category != Category.DORMANT;
    }

    public static PrismCube byId(String id) {
        for (var cube : values()) if (cube.id().equals(id)) return cube;
        return null;
    }
}
