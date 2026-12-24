package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import com.google.gson.JsonObject;
import java.util.Locale;

/**
 * An Adult or Evolved form that is defined but not playable yet. Its file lives in
 * {@code data/<ns>/entity/spectrobe_upcoming/} with the same layout as a playable species; the game only reads
 * what the Prizmod index needs (its place in the evolution line). Stats and the rest of the file are kept for the
 * chapter that makes it playable, when the file moves next to the Child species.
 */
public record UpcomingForm(int id, String key, SpectrobeType type, SpectrobeStage stage, String evolvesTo) {

    public UpcomingForm {
        key = normalize(key);
        evolvesTo = normalize(evolvesTo);
        if (!key.matches("[a-z0-9_]{1,64}")) throw new IllegalArgumentException("Invalid form key: " + key);
        if (!evolvesTo.isEmpty() && !evolvesTo.matches("[a-z0-9_]{1,64}")) throw new IllegalArgumentException(
            "Invalid evolution target: " + evolvesTo
        );
        if (type == null || stage == null) throw new IllegalArgumentException("Form " + key + " needs a type and a stage");
        if (stage == SpectrobeStage.CHILD) throw new IllegalArgumentException("Child forms are playable species, not upcoming: " + key);
    }

    public static UpcomingForm parse(JsonObject json) {
        var evolution = json.getAsJsonObject("evolution");
        String to = evolution != null && evolution.has("to") && !evolution.get("to").isJsonNull() ? evolution.get("to").getAsString() : "";
        return new UpcomingForm(
            json.get("id").getAsInt(),
            json.get("key").getAsString(),
            SpectrobeType.valueOf(json.get("type").getAsString().toUpperCase(Locale.ROOT)),
            SpectrobeStage.fromString(json.get("stage").getAsString()),
            to
        );
    }

    private static String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
    }
}
