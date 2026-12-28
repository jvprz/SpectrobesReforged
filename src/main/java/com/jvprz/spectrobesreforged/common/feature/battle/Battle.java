package com.jvprz.spectrobesreforged.common.feature.battle;

import java.util.Locale;
import net.minecraft.util.RandomSource;

/**
 * Battle math between Spectrobes and Krawl. Both use the same stat scale (a Spikan starts with 125 HP, 155 Attack and
 * 85 Defense); in the world their health is that HP divided by {@link #HP_SCALE}, so a hit fits Minecraft's own
 * damage. A hit does its move's power times Attack over Defense, times the element match-up, with a little variation.
 * Player weapons stay neutral: they deal their normal Minecraft damage.
 */
public final class Battle {
    private Battle() {}

    /** Stat HP per point of health in the world. */
    public static final int HP_SCALE = 5;
    /** Default damage against the element this one beats: Corona beats Aurora, Aurora beats Flash, Flash beats Corona. */
    public static final float ADVANTAGE = 1.5F;
    /** Default damage against the element that beats this one. */
    public static final float DISADVANTAGE = 0.67F;
    /** How much a hit can vary either way. */
    static final float SPREAD = 0.1F;

    /** The element match-up: {@link #advantage()}, {@link #disadvantage()} or 1. Unknown elements such as Dark are neutral. */
    public static float typeMultiplier(String attacker, String defender) {
        String a = norm(attacker), d = norm(defender);
        if (a.isEmpty() || d.isEmpty()) return 1;
        if (beats(a).equals(d)) return advantage();
        if (beats(d).equals(a)) return disadvantage();
        return 1;
    }

    /** The configured advantage, or {@link #ADVANTAGE} before the server config loads. */
    public static float advantage() {
        return com.jvprz.spectrobesreforged.common.config.Config.typeAdvantage();
    }

    /** The configured disadvantage, or {@link #DISADVANTAGE} before the server config loads. */
    public static float disadvantage() {
        return com.jvprz.spectrobesreforged.common.config.Config.typeDisadvantage();
    }

    /** The element this one is strong against, or "" for none. */
    static String beats(String element) {
        return switch (element) {
            case "CORONA" -> "AURORA";
            case "AURORA" -> "FLASH";
            case "FLASH" -> "CORONA";
            default -> "";
        };
    }

    /** The element this one is strong against, in lower case (as species data names it), or "" for none. */
    public static String strongAgainst(String element) {
        return beats(norm(element)).toLowerCase(Locale.ROOT);
    }

    /** The element this one is weak against, in lower case, or "" for none (such as Dark). */
    public static String weakAgainst(String element) {
        String e = norm(element);
        for (String other : new String[] {"CORONA", "AURORA", "FLASH"})
            if (!e.isEmpty() && beats(other).equals(e)) return other.toLowerCase(Locale.ROOT);
        return "";
    }

    private static String norm(String element) {
        return element == null ? "" : element.trim().toUpperCase(Locale.ROOT);
    }

    /** Damage of a hit before variation. */
    public static float damage(float power, int attack, int defense, String attacker, String defender) {
        return power * Math.max(1, attack) / (float) Math.max(1, defense) * typeMultiplier(attacker, defender);
    }

    /** Damage of a hit, varying by up to {@link #SPREAD} either way. */
    public static float damage(float power, int attack, int defense, String attacker, String defender, RandomSource random) {
        return damage(power, attack, defense, attacker, defender) * (1 - SPREAD + random.nextFloat() * 2 * SPREAD);
    }
}
