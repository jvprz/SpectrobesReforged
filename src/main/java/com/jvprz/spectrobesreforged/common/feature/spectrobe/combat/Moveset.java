package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

/**
 * How one Adult or Evolved species fights: its size, its basic attack (used on its own against nearby Krawl) and
 * its ability (unleashed with the scan key, after a short charge, then recharging). Each species can have unique
 * moves; the shared behavior (following, targeting, charging, recharge) lives in TeamCombat.
 */
public interface Moveset {

    /** Collision box of the fighter, in blocks. */
    float width();

    float height();

    /** Render scale of its model. */
    default float renderScale() {
        return 1F;
    }

    /** Animation clips for the two moves and for flinching. */
    default String basicAnimation() {
        return "attack";
    }

    default String abilityAnimation() {
        return "attack";
    }

    /** Looping clip while it charges up its ability, or null to keep its usual stance. */
    default String chargeAnimation() {
        return null;
    }

    default String hurtAnimation() {
        return "hurt";
    }

    /** How close to its target it must be to start each move, in blocks. */
    double basicReach();

    double abilityReach();

    /** How long each move lasts, and on which tick its animation ends, in ticks. */
    int basicTicks();

    int abilityTicks();

    default int basicAnimationEnd() {
        return basicTicks();
    }

    default int abilityAnimationEnd() {
        return abilityTicks();
    }

    /** One tick of the basic attack; {@code frame} counts from 1. */
    void basic(Strike strike, int frame);

    /** One tick of the ability; {@code frame} counts from 1. */
    void ability(Strike strike, int frame);
}
