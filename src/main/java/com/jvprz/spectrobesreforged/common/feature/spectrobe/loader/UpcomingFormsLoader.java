package com.jvprz.spectrobesreforged.common.feature.spectrobe.loader;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.UpcomingForm;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.UpcomingForms;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads the not-yet-playable Adult and Evolved forms from {@code entity/spectrobe_upcoming}. */
public class UpcomingFormsLoader extends SimpleJsonResourceReloadListener {

    public UpcomingFormsLoader() {
        super(new Gson(), "entity/spectrobe_upcoming");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> jsonMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        UpcomingForms.clear();
        for (var entry : jsonMap.entrySet()) {
            try {
                UpcomingForms.register(UpcomingForm.parse(entry.getValue().getAsJsonObject()));
            } catch (Exception e) {
                SpectrobesReforged.LOGGER.error("Failed loading upcoming Spectrobe form: {}", entry.getKey(), e);
            }
        }
        SpectrobesReforged.LOGGER.info("Upcoming Spectrobe forms loaded: {}", UpcomingForms.all().size());
    }
}
