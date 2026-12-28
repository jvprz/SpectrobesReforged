package com.jvprz.spectrobesreforged.common.feature.spectrobe.parts;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import java.util.List;

/**
 * Custom parts, as in the original games: items an Adult or Evolved Spectrobe wears, one at a time. Each species
 * has an attack part and a defense part; its model changes to {@code <species>_<part>} while it wears one.
 */
public final class CustomParts {

    public enum Type { ATTACK, DEFENSE }

    /** {@code model()} is the Spectrobe's synced part index: 1 for the attack part, 2 for the defense part. */
    public record Part(String id, String species, Type type) {
        public int model() {
            return type == Type.ATTACK ? 1 : 2;
        }
    }

    /** Attack parts raise damage dealt by this much; defense parts cut damage taken by this much. */
    public static final float ATTACK_BONUS = 0.2F, DEFENSE_BONUS = 0.2F;

    public static final List<Part> ALL = List.of(
        new Part("spincher", "spikan", Type.ATTACK),
        new Part("spinker", "spikan", Type.DEFENSE),
        new Part("zozitike", "zozane", Type.ATTACK),
        new Part("zozitank", "zozane", Type.DEFENSE),
        new Part("shasharp", "shakor", Type.ATTACK),
        new Part("shaspear", "shakor", Type.DEFENSE)
    );

    private CustomParts() {}

    public static Part byId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (var part : ALL) if (part.id().equals(id)) return part;
        return null;
    }

    /** Whether this part fits a Spectrobe of this species. */
    public static boolean fits(String partId, String species) {
        var part = byId(partId);
        return part != null && part.species().equals(species);
    }

    /** Parts a mystery stone can hold: those of species that can already be played as Adults. */
    public static List<String> discoverable() {
        return ALL.stream().filter(part -> {
            var species = SpectrobeSpeciesRegistry.getByKey(part.species());
            return species != null && species.initialStage() != SpectrobeStage.CHILD;
        }).map(Part::id).toList();
    }

    /** The part id of this species for a synced model index (1 attack, 2 defense), or null. */
    public static String forModel(String species, int model) {
        for (var part : ALL) if (part.species().equals(species) && part.model() == model) return part.id();
        return null;
    }

    /** The synced model index for a worn part id: 0 without a part. */
    public static int model(String partId) {
        var part = byId(partId);
        return part == null ? 0 : part.model();
    }
}
