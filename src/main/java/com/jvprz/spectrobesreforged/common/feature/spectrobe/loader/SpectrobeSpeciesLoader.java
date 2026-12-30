package com.jvprz.spectrobesreforged.common.feature.spectrobe.loader;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Attacks;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.*;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public class SpectrobeSpeciesLoader extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new Gson();

    public SpectrobeSpeciesLoader() {
        super(GSON, "entity/spectrobe");
    }

    @Override
    protected void apply(
        Map<ResourceLocation, JsonElement> jsonMap,
        ResourceManager resourceManager,
        ProfilerFiller profiler
    ) {
        SpectrobesReforged.LOGGER.info("Loading Spectrobe species...");

        SpectrobeSpeciesRegistry.clear();
        Attacks.invalidate();

        for (Map.Entry<ResourceLocation, JsonElement> entry : jsonMap.entrySet()) {
            ResourceLocation id = entry.getKey();
            try {
                SpectrobeSpecies species = parse(entry.getValue().getAsJsonObject());
                String key = species.key();

                SpectrobeSpeciesRegistry.register(species);

                SpectrobesReforged.LOGGER.debug("Loaded spectrobe: {}", key);
            } catch (Exception e) {
                SpectrobesReforged.LOGGER.error("Failed loading spectrobe: {}", id, e);
            }
        }

        SpectrobesReforged.LOGGER.info("Spectrobe species loaded: {}", SpectrobeSpeciesRegistry.all().size());
    }

    /** Parses one species file. Shared with tests so they read the shipped JSON exactly like the game. */
    public static SpectrobeSpecies parse(JsonObject json) {

        int idNum = json.get("id").getAsInt();
        String key = json.get("key").getAsString();

        SpectrobeType type = SpectrobeType.valueOf(json.get("type").getAsString().toUpperCase(Locale.ROOT));

        SpectrobeStage stage = SpectrobeStage.valueOf(json.get("stage").getAsString().toUpperCase(Locale.ROOT));

        int range = json.get("range").getAsInt();

        JsonObject stats = json.getAsJsonObject("stats");

        JsonObject hp = stats.getAsJsonObject("hp");
        JsonObject atk = stats.getAsJsonObject("attack");
        JsonObject def = stats.getAsJsonObject("defense");

        StatGrowth hpStat = new StatGrowth(
            hp.get("base").getAsInt(),
            hp.get("max").getAsInt(),
            hp.get("increment").getAsInt()
        );

        StatGrowth atkStat = new StatGrowth(
            atk.get("base").getAsInt(),
            atk.get("max").getAsInt(),
            atk.get("increment").getAsInt()
        );

        StatGrowth defStat = new StatGrowth(
            def.get("base").getAsInt(),
            def.get("max").getAsInt(),
            def.get("increment").getAsInt()
        );

        int moveSpeed = stats.get("move_speed").getAsInt();
        int chargeSpeed = stats.get("charge_speed").getAsInt();

        JsonObject support = stats.getAsJsonObject("support");

        SupportStats supportStats = new SupportStats(
            support.get("attack").getAsInt(),
            support.get("defense").getAsInt(),
            support.get("speed").getAsInt(),
            support.get("charge").getAsInt()
        );

        SpectrobeStats spectrobeStats = new SpectrobeStats(
            hpStat,
            atkStat,
            defStat,
            moveSpeed,
            chargeSpeed,
            supportStats
        );

        JsonObject evolutionJson = json.getAsJsonObject("evolution");

        SpectrobeSpecies.EvolutionData evolution = new SpectrobeSpecies.EvolutionData(
            evolutionJson.get("to").getAsString(),
            evolutionJson.get("minerals_required").getAsInt(),
            evolutionJson.has("level_required") ? evolutionJson.get("level_required").getAsInt() : 0,
            evolutionJson.has("battles_required") ? evolutionJson.get("battles_required").getAsInt() : 0
        );

        List<String> textures = GSON.fromJson(json.get("textures"), new TypeToken<List<String>>() {}.getType());

        SpectrobeSpecies species = new SpectrobeSpecies(
            idNum,
            key,
            type,
            stage,
            range,
            spectrobeStats,
            evolution,
            textures,
            CompanionProfile.parse(json.getAsJsonObject("companion")),
            favoriteBiomes(json.getAsJsonObject("habitat")),
            SpeciesCombat.parse(json.getAsJsonObject("combat"))
        );
        return species;
    }

    private static List<String> favoriteBiomes(JsonObject habitat) {
        if (habitat == null || !habitat.has("favorite_biomes")) return List.of();
        var result = new java.util.ArrayList<String>();
        for (JsonElement biome : habitat.getAsJsonArray("favorite_biomes")) {
            var id = ResourceLocation.tryParse(biome.getAsString());
            if (id == null) throw new IllegalArgumentException("Invalid favorite biome: " + biome);
            result.add(id.toString());
        }
        return result;
    }
}
