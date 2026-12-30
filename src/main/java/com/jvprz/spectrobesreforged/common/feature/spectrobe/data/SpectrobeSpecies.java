package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SpectrobeSpecies {

    private final int id;
    private final String key;
    private final SpectrobeType type;
    private final SpectrobeStage initialStage;
    private final int range;
    private final SpectrobeStats stats;
    private final EvolutionData evolution;
    private final List<String> textures;
    private final CompanionProfile companion;
    private final java.util.Set<String> favoriteBiomes;
    private final SpeciesCombat combat;

    public SpectrobeSpecies(
        int id,
        String key,
        SpectrobeType type,
        SpectrobeStage initialStage,
        int range,
        SpectrobeStats stats,
        EvolutionData evolution,
        List<String> textures
    ) {
        this(id, key, type, initialStage, range, stats, evolution, textures, CompanionProfile.DEFAULT);
    }

    public SpectrobeSpecies(
        int id,
        String key,
        SpectrobeType type,
        SpectrobeStage initialStage,
        int range,
        SpectrobeStats stats,
        EvolutionData evolution,
        List<String> textures,
        CompanionProfile companion
    ) {
        this(id, key, type, initialStage, range, stats, evolution, textures, companion, List.of());
    }

    public SpectrobeSpecies(
        int id,
        String key,
        SpectrobeType type,
        SpectrobeStage initialStage,
        int range,
        SpectrobeStats stats,
        EvolutionData evolution,
        List<String> textures,
        CompanionProfile companion,
        List<String> favoriteBiomes
    ) {
        this(id, key, type, initialStage, range, stats, evolution, textures, companion, favoriteBiomes, null);
    }

    public SpectrobeSpecies(
        int id,
        String key,
        SpectrobeType type,
        SpectrobeStage initialStage,
        int range,
        SpectrobeStats stats,
        EvolutionData evolution,
        List<String> textures,
        CompanionProfile companion,
        List<String> favoriteBiomes,
        SpeciesCombat combat
    ) {
        this.combat = combat;
        this.id = id;
        this.key = normalizeKey(key);
        this.type = type;
        this.initialStage = initialStage;
        this.range = clamp(range, 1, 10);
        this.stats = stats != null ? stats : SpectrobeStats.empty();
        this.evolution = evolution != null ? evolution : EvolutionData.none();
        this.textures = normalizeTextures(this.key, textures);
        this.companion = companion != null ? companion : CompanionProfile.DEFAULT;
        this.favoriteBiomes = favoriteBiomes == null ? java.util.Set.of() : java.util.Set.copyOf(favoriteBiomes);
    }

    /** Biome ids (for example {@code minecraft:desert}) where this species' fossils turn up more often. */
    public java.util.Set<String> favoriteBiomes() {
        return favoriteBiomes;
    }

    /** Fighter size and attack names from the species JSON's {@code combat} block, or the defaults. */
    public SpeciesCombat combat() {
        return combat != null ? combat : SpeciesCombat.DEFAULT;
    }

    /** Whether the species JSON sets its own combat block. */
    public boolean hasOwnCombat() {
        return combat != null;
    }

    /** Companion behavior and rendering hints from the species JSON's {@code companion} block. */
    public CompanionProfile companion() {
        return companion;
    }

    public int id() {
        return id;
    }

    public String key() {
        return key;
    }

    public SpectrobeType type() {
        return type;
    }

    public SpectrobeStage initialStage() {
        return initialStage;
    }

    public int range() {
        return range;
    }

    public SpectrobeStats stats() {
        return stats;
    }

    public EvolutionData evolution() {
        return evolution;
    }

    public List<String> textures() {
        return textures;
    }

    public String textureForVariant(int variant) {
        if (textures.isEmpty()) {
            return "entity/spectrobe/" + key + "/" + key + "_color_0";
        }
        int idx = clamp(variant, 0, textures.size() - 1);
        return textures.get(idx);
    }

    public boolean canEvolve() {
        return evolution.canEvolve();
    }

    private static String normalizeKey(String key) {
        if (key == null) return "";
        return key.trim().toLowerCase(Locale.ROOT);
    }

    private static List<String> normalizeTextures(String key, List<String> in) {
        List<String> out = new ArrayList<>();
        if (in != null) {
            for (String s : in) {
                if (s != null && !s.isBlank()) {
                    out.add(s.trim());
                }
            }
        }

        // Queremos siempre 3 texturas como fallback para variantes 0,1,2
        if (out.isEmpty()) {
            out.add("entity/spectrobe/" + key + "/" + key + "_color_0");
            out.add("entity/spectrobe/" + key + "/" + key + "_color_1");
            out.add("entity/spectrobe/" + key + "/" + key + "_color_2");
        } else if (out.size() == 1) {
            out.add(out.get(0));
            out.add(out.get(0));
        } else if (out.size() == 2) {
            out.add(out.get(0));
        } else if (out.size() > 3) {
            out = new ArrayList<>(out.subList(0, 3));
        }

        return List.copyOf(out);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static final class EvolutionData {

        private final String to;
        private final int mineralsRequired;
        private final int levelRequired, battlesRequired;

        public EvolutionData(String to, int mineralsRequired) {
            this(to, mineralsRequired, 0, 0);
        }

        public EvolutionData(String to, int mineralsRequired, int levelRequired, int battlesRequired) {
            this.to = normalizeKey(to);
            this.mineralsRequired = Math.max(0, mineralsRequired);
            this.levelRequired = Math.clamp(levelRequired, 0, 100);
            this.battlesRequired = Math.max(0, battlesRequired);
        }

        public int levelRequired() {
            return levelRequired;
        }

        public int battlesRequired() {
            return battlesRequired;
        }

        public String to() {
            return to;
        }

        public int mineralsRequired() {
            return mineralsRequired;
        }

        public boolean canEvolve() {
            return !to.isBlank();
        }

        public static EvolutionData none() {
            return new EvolutionData("", 0);
        }
    }
}
