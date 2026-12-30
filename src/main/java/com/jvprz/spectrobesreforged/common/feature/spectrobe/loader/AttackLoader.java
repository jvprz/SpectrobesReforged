package com.jvprz.spectrobesreforged.common.feature.spectrobe.loader;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.AttackDefinition;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Attacks;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Particles;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads Spectrobe attacks from {@code data/<namespace>/attacks/<name>.json}; the file name is the attack's name. */
public class AttackLoader extends SimpleJsonResourceReloadListener {

    public AttackLoader() {
        super(new Gson(), "attacks");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsonMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, AttackDefinition> loaded = new HashMap<>();
        for (var entry : jsonMap.entrySet()) {
            var id = entry.getKey();
            try {
                var attack = Attacks.parse(entry.getValue());
                check(attack);
                if (loaded.put(id.getPath(), attack) != null)
                    SpectrobesReforged.LOGGER.warn("Spectrobe attack '{}' is defined twice; keeping {}", id.getPath(), id);
            } catch (Exception e) {
                SpectrobesReforged.LOGGER.error("Failed loading Spectrobe attack: {}", id, e);
            }
        }
        Attacks.replace(loaded);
        SpectrobesReforged.LOGGER.info("Spectrobe attacks loaded: {}", loaded.size());
    }

    /** Rejects sounds and particles the game does not know, so a typo fails on load rather than mid-fight. */
    private static void check(AttackDefinition attack) {
        for (var sound : attack.allSounds())
            if (!ModSounds.SFX.containsKey(sound.sound())) throw new IllegalArgumentException("Unknown sound: " + sound.sound());
        for (var burst : attack.allBursts())
            if (!Particles.known(burst.particle())) throw new IllegalArgumentException("Unknown particle: " + burst.particle());
        if (attack.windup() != null && !Particles.known(attack.windup().particle()))
            throw new IllegalArgumentException("Unknown particle: " + attack.windup().particle());
    }
}
