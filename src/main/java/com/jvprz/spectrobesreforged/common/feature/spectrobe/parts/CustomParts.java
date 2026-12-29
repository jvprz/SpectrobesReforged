package com.jvprz.spectrobesreforged.common.feature.spectrobe.parts;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import java.util.List;

/**
 * Custom parts: upgrade items an Adult or Evolved Spectrobe wears, one at a time, like a smithing upgrade. Each
 * species has an attack upgrade and a defense upgrade ({@code <species>_attack_upgrade}); while it wears one it
 * takes that upgrade's form, and its model changes to {@code <species>_<form>}.
 */
public final class CustomParts {

    public enum Type { ATTACK, DEFENSE }

    /** {@code model()} is the Spectrobe's synced part index: 1 for the attack part, 2 for the defense part. */
    public record Part(String id, String species, Type type, String form) {
        static Part upgrade(String species, Type type, String form) {
            return new Part(species + (type == Type.ATTACK ? "_attack_upgrade" : "_defense_upgrade"), species, type, form);
        }

        /** Translation key of the form's name, such as Spincher. */
        public String formKey() {
            return "spectrobesreforged.form." + form;
        }

        public int model() {
            return type == Type.ATTACK ? 1 : 2;
        }
    }

    /** Attack parts raise damage dealt by this much; defense parts cut damage taken by this much. */
    public static final float ATTACK_BONUS = 0.2F, DEFENSE_BONUS = 0.2F;

    public static final List<Part> ALL = List.of(
        Part.upgrade("spikan", Type.ATTACK, "spincher"),
        Part.upgrade("spikan", Type.DEFENSE, "spinker"),
        Part.upgrade("zozane", Type.ATTACK, "zozitike"),
        Part.upgrade("zozane", Type.DEFENSE, "zozitank"),
        Part.upgrade("shakor", Type.ATTACK, "shasharp"),
        Part.upgrade("shakor", Type.DEFENSE, "shaspear"),
        Part.upgrade("komanoto", Type.ATTACK, "komahalo"),
        Part.upgrade("komanoto", Type.DEFENSE, "komarupin")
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

    /** The form this species takes for a synced model index (1 attack, 2 defense), or null. */
    public static String forModel(String species, int model) {
        for (var part : ALL) if (part.species().equals(species) && part.model() == model) return part.form();
        return null;
    }

    /** The synced model index for a worn part id: 0 without a part. */
    public static int model(String partId) {
        var part = byId(partId);
        return part == null ? 0 : part.model();
    }
}
