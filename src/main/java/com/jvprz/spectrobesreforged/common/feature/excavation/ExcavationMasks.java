package com.jvprz.spectrobesreforged.common.feature.excavation;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Masks are generated from the existing fossil sprites, and work on dedicated servers. */
public final class ExcavationMasks {

    private static final Map<String, boolean[]> MASKS = load();

    private ExcavationMasks() {}

    private static Map<String, boolean[]> load() {
        var result = new HashMap<String, boolean[]>();
        try (var stream = ExcavationMasks.class.getResourceAsStream("/data/spectrobesreforged/excavation_masks.json")) {
            if (stream == null) throw new IllegalStateException("Missing excavation masks");
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            json.entrySet().forEach(entry -> {
                String bits = entry.getValue().getAsString();
                if (
                    bits.length() != ExcavationPuzzle.LEGACY_WIDTH * ExcavationPuzzle.HEIGHT
                ) throw new IllegalStateException("Invalid mask");
                boolean[] mask = new boolean[bits.length()];
                for (int i = 0; i < bits.length(); i++) mask[i] = bits.charAt(i) == '1';
                result.put(entry.getKey(), mask);
            });
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load excavation masks", e);
        }
        return Map.copyOf(result);
    }

    public static boolean[] get(String species) {
        boolean[] mask = MASKS.get(species);
        return mask == null ? null : mask.clone();
    }

    public static boolean[] rotate(boolean[] mask, int turns) {
        int size = ExcavationPuzzle.LEGACY_WIDTH;
        if (mask.length != size * size) throw new IllegalArgumentException("Invalid specimen template");
        var rotated = new boolean[mask.length];
        for (int i = 0; i < mask.length; i++) {
            if (!mask[i]) continue;
            int x = i % size,
                y = i / size;
            for (int turn = 0; turn < turns; turn++) {
                int nextX = size - 1 - y;
                y = x;
                x = nextX;
            }
            rotated[y * size + x] = true;
        }
        return rotated;
    }

    /** Fit the silhouette inside the working area, then bury it at a seeded position. */
    public static boolean[] place(boolean[] mask, long seed) {
        int minX = 32,
            minY = 32,
            maxX = -1,
            maxY = -1;
        for (int i = 0; i < mask.length; i++) {
            if (!mask[i]) continue;
            minX = Math.min(minX, i % 32);
            minY = Math.min(minY, i / 32);
            maxX = Math.max(maxX, i % 32);
            maxY = Math.max(maxY, i / 32);
        }
        if (maxX < 0) return mask.clone();
        var random = new java.util.Random(seed ^ 0x64C1B79D2F0E381AL);
        int width = maxX - minX + 1,
            height = maxY - minY + 1;
        double fit = Math.min(1, 22.0 / Math.max(width, height));
        int placedWidth = Math.max(1, (int) Math.round(width * fit));
        int placedHeight = Math.max(1, (int) Math.round(height * fit));
        int x = random.nextInt(2, ExcavationPuzzle.WIDTH - 1 - placedWidth);
        int y = random.nextInt(2, ExcavationPuzzle.HEIGHT - 1 - placedHeight);
        var placed = new boolean[ExcavationPuzzle.CELLS];
        for (int i = 0; i < mask.length; i++) {
            if (!mask[i]) continue;
            int px = (((i % 32) - minX) * placedWidth) / width;
            int py = ((i / 32 - minY) * placedHeight) / height;
            placed[(y + py) * ExcavationPuzzle.WIDTH + x + px] = true;
        }
        return placed;
    }
}
