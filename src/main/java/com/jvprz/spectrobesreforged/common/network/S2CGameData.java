package com.jvprz.spectrobesreforged.common.network;

import com.google.gson.Gson;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.data.KrawlDefinition;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Attacks;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.CombatProfile;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.CompanionProfile;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.UpcomingForms;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Bounded, server-authoritative display data. Never writes into the server registries on receipt. */
public record S2CGameData(String json) implements CustomPacketPayload {
    private static final int MAX_JSON = 200_000;
    private static final Gson GSON = new Gson();
    public static final Type<S2CGameData> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "game_data")
    );
    public static final StreamCodec<FriendlyByteBuf, S2CGameData> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeUtf(packet.json, MAX_JSON),
        buf -> new S2CGameData(buf.readUtf(MAX_JSON))
    );

    public S2CGameData {
        if (json == null || json.length() > MAX_JSON) throw new IllegalArgumentException(
            "Game data exceeds network limit"
        );
    }

    public record EvolutionRequirements(int minerals, int level, int battles) {
        public EvolutionRequirements {
            if (minerals < 0 || level < 0 || level > 100 || battles < 0) {
                throw new IllegalArgumentException("Invalid evolution requirements");
            }
        }
    }

    /** What the Prizmod species index needs to list a species before the player owns one. */
    /**
     * {@code adult} and {@code evolved} name the rest of the species' evolution line (not playable yet), or are
     * empty where the data does not go that far. {@code stats} is HP, attack and defense as base and max pairs
     * (empty from older servers); {@code biomes} are the biome ids the species favors.
     */
    public record IndexEntry(int number, String element, String adult, String evolved, List<Integer> stats, List<String> biomes) {
        public IndexEntry(int number, String element) {
            this(number, element, "", "");
        }

        public IndexEntry(int number, String element, String adult, String evolved) {
            this(number, element, adult, evolved, List.of(), List.of());
        }

        public IndexEntry {
            adult = adult == null ? "" : adult;
            evolved = evolved == null ? "" : evolved;
            stats = stats == null || stats.size() != 6 ? List.of() : List.copyOf(stats);
            biomes = biomes == null ? List.of() : biomes.stream().limit(16).filter(b -> b != null && b.length() <= 128).sorted().toList();
            if (!adult.isEmpty() && !adult.matches("[a-z0-9_]{1,64}") || !evolved.isEmpty() && !evolved.matches("[a-z0-9_]{1,64}")) {
                throw new IllegalArgumentException("Invalid evolution line");
            }
        }
    }

    public record Snapshot(
        Map<String, Integer> ranges,
        List<KrawlDefinition> krawl,
        Map<String, EvolutionRequirements> evolution,
        Map<String, CompanionProfile> companions,
        Map<String, IndexEntry> index,
        Map<String, CombatProfile> combat,
        CombatProfile defaultCombat
    ) {
        public Snapshot(
            Map<String, Integer> ranges,
            List<KrawlDefinition> krawl,
            Map<String, EvolutionRequirements> evolution,
            Map<String, CompanionProfile> companions,
            Map<String, IndexEntry> index
        ) {
            this(ranges, krawl, evolution, companions, index, Map.of(), null);
        }

        public Snapshot(Map<String, Integer> ranges, List<KrawlDefinition> krawl) {
            this(ranges, krawl, Map.of(), Map.of(), Map.of());
        }

        public Snapshot(
            Map<String, Integer> ranges,
            List<KrawlDefinition> krawl,
            Map<String, EvolutionRequirements> evolution
        ) {
            this(ranges, krawl, evolution, Map.of(), Map.of());
        }

        public Snapshot {
            if (
                ranges == null || krawl == null || ranges.size() > 1024 || krawl.size() > 128
            ) throw new IllegalArgumentException("Invalid definition counts");
            ranges = Map.copyOf(ranges);
            krawl = List.copyOf(krawl);
            ranges.forEach((key, range) -> {
                if (!key.matches("[a-z0-9_]{1,64}") || range < 1 || range > 10) throw new IllegalArgumentException(
                    "Invalid scan definition"
                );
            });
            evolution = evolution == null ? Map.of() : Map.copyOf(evolution);
            if (!ranges.keySet().containsAll(evolution.keySet())) throw new IllegalArgumentException(
                "Unknown evolution species"
            );
            companions = companions == null ? Map.of() : Map.copyOf(companions);
            if (!ranges.keySet().containsAll(companions.keySet())) throw new IllegalArgumentException(
                "Unknown companion species"
            );
            index = index == null ? Map.of() : Map.copyOf(index);
            if (!ranges.keySet().containsAll(index.keySet())) throw new IllegalArgumentException("Unknown index species");
            combat = combat == null ? Map.of() : Map.copyOf(combat);
            if (!ranges.keySet().containsAll(combat.keySet())) throw new IllegalArgumentException("Unknown combat species");
            for (var profile : combat.values()) if (profile == null) throw new IllegalArgumentException("Invalid combat profile");
            var keys = new HashSet<String>();
            for (var def : krawl)
                if (
                    def == null ||
                    def.key() == null ||
                    !def.key().matches("[a-z0-9_]{1,64}") ||
                    !keys.add(def.key()) ||
                    def.entity() == null ||
                    def.stats() == null ||
                    def.ai() == null ||
                    def.combat() == null
                ) throw new IllegalArgumentException("Invalid Krawl definition");
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public Snapshot snapshot() {
        return GSON.fromJson(json, Snapshot.class);
    }

    private static List<Integer> stats(com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStats stats) {
        return List.of(stats.hp().base(), stats.hp().max(), stats.attack().base(), stats.attack().max(),
            stats.defense().base(), stats.defense().max());
    }

    public static S2CGameData capture() {
        Map<String, Integer> ranges = new TreeMap<>();
        Map<String, EvolutionRequirements> evolution = new TreeMap<>();
        Map<String, CompanionProfile> companions = new TreeMap<>();
        Map<String, IndexEntry> index = new TreeMap<>();
        Map<String, CombatProfile> combat = new TreeMap<>();
        SpectrobeSpeciesRegistry.all().forEach(species -> {
            // Only species with their own moves; the rest use the default profile sent once.
            if (species.hasOwnCombat()) combat.put(species.key(), Attacks.profile(species.key()));
            ranges.put(species.key(), species.range());
            companions.put(species.key(), species.companion());
            var line = UpcomingForms.lineOf(species);
            index.put(
                species.key(),
                new IndexEntry(species.id(), species.type().name().toLowerCase(java.util.Locale.ROOT), line.adult(), line.evolved(),
                    stats(species.stats()), List.copyOf(species.favoriteBiomes()))
            );
            var rules = species.evolution();
            if (rules.canEvolve()) evolution.put(
                species.key(),
                new EvolutionRequirements(rules.mineralsRequired(), rules.levelRequired(), rules.battlesRequired())
            );
        });
        return new S2CGameData(GSON.toJson(new Snapshot(ranges, List.copyOf(KrawlRegistry.all()), evolution, companions, index, combat, Attacks.fallback())));
    }
}
