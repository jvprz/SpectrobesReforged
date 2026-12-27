package com.jvprz.spectrobesreforged.common.feature.krawl.ai;

import java.util.Locale;

/**
 * How a Krawl attacks, read from {@code ai.type} in its data file. New Krawl only need the right type to reuse an
 * attack; nothing in the code checks species names.
 */
public enum KrawlAttack {
    /** One hit at the middle of the attack animation. */
    MELEE(0, 0),
    /** Three quick claw hits (Swatwig). */
    COMBO(0, 0),
    /** A shockwave in a cone in front (Petrova, Pildova). */
    SLAM(0, 0),
    /** Two shots from range; backs away when the target gets close (Plasova). */
    RANGED(4, 12),
    /** A short-range spore cloud (Moldova). */
    SPORES(0, 4),
    /** Lobs a bomb that lands, fizzes and explodes; keeps its distance (Swarmec). */
    BOMBER(5, 10);

    /** Below this distance a ranged Krawl backs away; 0 means it never does. */
    public final double retreatDistance;
    /** Farthest distance it attacks from; 0 for melee styles. */
    public final double attackDistance;

    KrawlAttack(double retreatDistance, double attackDistance) {
        this.retreatDistance = retreatDistance;
        this.attackDistance = attackDistance;
    }

    /** Melee styles walk up to the target; the others keep their distance. */
    public boolean melee() {
        return attackDistance == 0;
    }

    public static KrawlAttack of(String type) {
        if (type == null) return MELEE;
        try {
            return valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return MELEE;
        }
    }
}
