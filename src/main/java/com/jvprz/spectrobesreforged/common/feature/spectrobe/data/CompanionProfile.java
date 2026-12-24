package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionTemperament;
import java.util.Locale;

/**
 * How a species behaves and is drawn as a companion, read from the optional {@code companion} block
 * of its species JSON. Species without the block (for example from a datapack) get {@link #DEFAULT}.
 *
 * <pre>{@code
 * "companion": {
 *   "rig": "detailed",                // basic | expressive | extended | detailed
 *   "temperament": { "pace": 0.9, "curiosity_interval": 250, "stroll_interval": 200 },
 *   "reaction_ticks": { "happy": 25, "eat": 29 },
 *   "cry": "spiko",                   // entity.<cry>.cry sound
 *   "voice_speed": 0.84,
 *   "hold_interest": true,            // defaults to true for detailed rigs
 *   "carry": { "bone": "item", "point": "pivot", "lift": 1, "mouth_angle": -11.25 },
 *   "head_anchor": [0, 5, -4],        // omitted: the head bone's own pivot
 *   "hover": { "min": 0.9, "max": 2.0 } // omitted: walks on the ground
 * }
 * }</pre>
 *
 * @param carryPoint model-space carry position, or {@code null} to use the carry bone's pivot
 * @param carryMouthAngle degrees the mouth bone is held open while carrying, or {@code null}
 * @param headAnchor model-space pivot for head look on legacy rigs, or {@code null} for the bone pivot
 * @param hover blocks above the ground a flying companion drifts between, or {@code null} if it walks
 */
public record CompanionProfile(
    Rig rig,
    boolean holdInterest,
    CompanionTemperament temperament,
    int happyTicks,
    int eatTicks,
    String cry,
    double voiceSpeed,
    String carryBone,
    float[] carryPoint,
    float carryLift,
    Float carryMouthAngle,
    float[] headAnchor,
    Hover hover
) {

    /** A low, gently varying flight height: never far above the ground the companion is crossing. */
    public record Hover(double min, double max) {
        public static final double LIMIT = 3.0;

        public Hover {
            min = Math.clamp(min, 0.3, LIMIT);
            max = Math.clamp(max, min, LIMIT);
        }
    }

    /** Animation rigs, from simplest to richest. Each level includes the behavior of the previous one. */
    public enum Rig {
        /** Shared clips only. */
        BASIC,
        /** Adds the happy reaction to the shared clips. */
        EXPRESSIVE,
        /** Uses the full companion animation set (run, sniff, jump, interested…). */
        EXTENDED,
        /** Extended set plus voice, blink and cry controllers, and corrected head look. */
        DETAILED;

        public boolean expressive() {
            return compareTo(EXPRESSIVE) >= 0;
        }

        public boolean extendedMovement() {
            return compareTo(EXTENDED) >= 0;
        }

        public boolean detailed() {
            return this == DETAILED;
        }
    }

    public static final float[] DEFAULT_CARRY_POINT = { 0, 6, -4 };

    public static final CompanionProfile DEFAULT = new CompanionProfile(
        Rig.BASIC,
        false,
        CompanionTemperament.DEFAULT,
        20,
        24,
        "komainu",
        1,
        "body",
        DEFAULT_CARRY_POINT,
        0,
        null,
        null,
        null
    );

    public CompanionProfile {
        if (rig == null) rig = Rig.BASIC;
        if (temperament == null) temperament = CompanionTemperament.DEFAULT;
        happyTicks = Math.clamp(happyTicks, 1, 200);
        eatTicks = Math.clamp(eatTicks, 1, 200);
        cry = cry == null || !cry.matches("[a-z0-9_]{1,64}") ? "komainu" : cry;
        voiceSpeed = Math.clamp(voiceSpeed, .1, 4);
        carryBone = carryBone == null || carryBone.isBlank() ? "body" : carryBone;
        if (carryPoint != null && carryPoint.length != 3) carryPoint = DEFAULT_CARRY_POINT;
        if (headAnchor != null && headAnchor.length != 3) headAnchor = null;
    }

    /** Parses the {@code companion} block; {@code null} or missing fields fall back to the defaults. */
    public static CompanionProfile parse(JsonObject json) {
        if (json == null) return DEFAULT;
        Rig rig = json.has("rig") ? Rig.valueOf(json.get("rig").getAsString().toUpperCase(Locale.ROOT)) : Rig.BASIC;

        var temperament = CompanionTemperament.DEFAULT;
        if (json.has("temperament")) {
            var t = json.getAsJsonObject("temperament");
            temperament = new CompanionTemperament(
                number(t, "pace", temperament.pace()),
                (int) number(t, "curiosity_interval", temperament.curiosityInterval()),
                (int) number(t, "stroll_interval", temperament.strollInterval())
            );
        }

        int happy = DEFAULT.happyTicks(), eat = DEFAULT.eatTicks();
        if (json.has("reaction_ticks")) {
            var r = json.getAsJsonObject("reaction_ticks");
            happy = (int) number(r, "happy", happy);
            eat = (int) number(r, "eat", eat);
        }

        String bone = DEFAULT.carryBone();
        float[] point = DEFAULT_CARRY_POINT;
        float lift = 0;
        Float mouth = null;
        if (json.has("carry")) {
            var c = json.getAsJsonObject("carry");
            if (c.has("bone")) bone = c.get("bone").getAsString();
            if (c.has("point")) {
                var value = c.get("point");
                if (value.isJsonArray()) point = vector(value.getAsJsonArray());
                else if ("pivot".equals(value.getAsString())) point = null;
                else throw new IllegalArgumentException("carry.point must be \"pivot\" or [x, y, z]");
            }
            lift = (float) number(c, "lift", 0);
            if (c.has("mouth_angle")) mouth = c.get("mouth_angle").getAsFloat();
        }

        return new CompanionProfile(
            rig,
            json.has("hold_interest") ? json.get("hold_interest").getAsBoolean() : rig.detailed(),
            temperament,
            happy,
            eat,
            json.has("cry") ? json.get("cry").getAsString() : DEFAULT.cry(),
            number(json, "voice_speed", 1),
            bone,
            point,
            lift,
            mouth,
            json.has("head_anchor") ? vector(json.getAsJsonArray("head_anchor")) : null,
            json.has("hover") ? hover(json.getAsJsonObject("hover")) : null
        );
    }

    private static Hover hover(JsonObject json) {
        double min = number(json, "min", 0.9);
        return new Hover(min, number(json, "max", Math.max(min, 2.0)));
    }

    /** Ticks the happy or eating reaction lasts, including the main controller's transition. */
    public int reactionTicks(boolean eating) {
        return eating ? eatTicks : happyTicks;
    }

    private static double number(JsonObject json, String key, double fallback) {
        JsonElement value = json.get(key);
        return value == null || value.isJsonNull() ? fallback : value.getAsDouble();
    }

    private static float[] vector(JsonArray array) {
        if (array.size() != 3) throw new IllegalArgumentException("Expected [x, y, z]");
        return new float[] { array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat() };
    }
}
