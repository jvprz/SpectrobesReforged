package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import com.google.gson.JsonObject;

/**
 * The optional {@code combat} block of a species JSON: the fighter's size and the attack files it uses.
 *
 * <pre>{@code
 * "combat": { "size": [1.4, 2.0], "scale": 1, "basic": "pounce_bite", "ability": "chawjaw" }
 * }</pre>
 *
 * Species without it fight with the default size and the {@code basic_strike} / {@code basic_smash} attacks.
 */
public record SpeciesCombat(float width, float height, float scale, String basic, String ability) {

    public static final SpeciesCombat DEFAULT = new SpeciesCombat(1F, 1.6F, 1F, "basic_strike", "basic_smash");

    public SpeciesCombat {
        if (!(width > 0 && width <= 8 && height > 0 && height <= 8 && scale > 0 && scale <= 4))
            throw new IllegalArgumentException("Invalid fighter size");
        if (!valid(basic) || !valid(ability)) throw new IllegalArgumentException("Invalid attack name");
    }

    private static boolean valid(String name) {
        return name != null && name.matches("[a-z0-9_]{1,64}");
    }

    public static SpeciesCombat parse(JsonObject json) {
        if (json == null) return null;
        var size = json.getAsJsonArray("size");
        return new SpeciesCombat(
            size.get(0).getAsFloat(),
            size.get(1).getAsFloat(),
            json.has("scale") ? json.get("scale").getAsFloat() : 1F,
            json.get("basic").getAsString(),
            json.get("ability").getAsString()
        );
    }
}
