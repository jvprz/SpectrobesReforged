package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

/**
 * How one Adult or Evolved species fights: its collision box, its render scale, its basic attack (used on its own
 * against nearby Krawl) and its ability (unleashed with the scan key, after a short charge). Built from the species
 * JSON's {@code combat} block and the attack files it names.
 */
public record CombatProfile(float width, float height, float scale, AttackDefinition basic, AttackDefinition ability) {
    public CombatProfile {
        if (!(width > 0 && width <= 8 && height > 0 && height <= 8 && scale > 0 && scale <= 4))
            throw new IllegalArgumentException("Invalid fighter size");
        if (basic == null || ability == null) throw new IllegalArgumentException("Missing attack");
    }

    /** The attack for a {@code strike} value: 2 is the ability, anything else the basic attack. */
    public AttackDefinition attack(boolean ability) {
        return ability ? this.ability : basic;
    }
}
