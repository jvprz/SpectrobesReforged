package com.jvprz.spectrobesreforged.common.feature.spectrobe.registry;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.UpcomingForm;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Adult and Evolved forms that are defined but not playable. Kept apart from {@link SpectrobeSpeciesRegistry}
 * so nothing can spawn, awaken, trade or command one of them; only the species index reads this.
 */
public final class UpcomingForms {

    private static final Map<String, UpcomingForm> FORMS = new HashMap<>();

    private UpcomingForms() {}

    public static void register(UpcomingForm form) {
        if (FORMS.putIfAbsent(form.key(), form) != null) throw new IllegalStateException("Duplicate upcoming form: " + form.key());
    }

    public static UpcomingForm get(String key) {
        return key == null ? null : FORMS.get(key);
    }

    public static Collection<UpcomingForm> all() {
        return FORMS.values();
    }

    public static void clear() {
        FORMS.clear();
    }

    /** The rest of a child's evolution line, as far as the data goes. */
    public record Line(String adult, String evolved) {
        public static final Line NONE = new Line("", "");
    }

    public static Line lineOf(SpectrobeSpecies child) {
        if (child == null || !child.canEvolve()) return Line.NONE;
        var playable = SpectrobeSpeciesRegistry.getByKey(child.evolution().to());
        if (playable != null && playable.initialStage() == SpectrobeStage.ADULT) {
            var next = get(playable.evolution().to());
            return new Line(playable.key(), next == null ? "" : next.key());
        }
        var adult = get(child.evolution().to());
        if (adult == null || adult.stage() != SpectrobeStage.ADULT) return Line.NONE;
        var evolved = get(adult.evolvesTo());
        return new Line(adult.key(), evolved != null && evolved.stage() == SpectrobeStage.EVOLVED ? evolved.key() : "");
    }
}
