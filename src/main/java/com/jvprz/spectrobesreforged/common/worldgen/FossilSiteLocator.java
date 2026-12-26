package com.jvprz.spectrobesreforged.common.worldgen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.biome.FeatureSorter;

/**
 * Finds the nearest ancient ruins or meteorite crater. Sites are features, not structures, so vanilla
 * {@code /locate} cannot see them. This replays the game's own decoration seeds (as in
 * {@code ChunkGenerator.applyBiomeDecoration}) to know which chunks roll a site and where, then checks the biome
 * and, from the terrain noise, whether the ground is level and dry enough for it. Columns that generation has
 * already tried are answered from {@link FossilSiteLedger} instead.
 */
public final class FossilSiteLocator {

    public enum Kind {
        RUINS("ancient_ruins", 2),
        CRATER("meteor_crater", 4);

        final String key;
        /** Highest surface spread the feature accepts (see the features' own place checks). */
        final int maxUnevenness;

        Kind(String key, int maxUnevenness) {
            this.key = key;
            this.maxUnevenness = maxUnevenness;
        }

        public String key() {
            return key;
        }
    }

    /** {@code confirmed}: generation built it there. Otherwise the terrain there has not been generated yet. */
    public record Result(BlockPos pos, boolean confirmed) {}

    private FossilSiteLocator() {}

    private static java.lang.reflect.Field featuresPerStep;

    @SuppressWarnings("unchecked")
    private static List<FeatureSorter.StepFeatureData> steps(ChunkGenerator generator) throws ReflectiveOperationException {
        if (featuresPerStep == null) {
            var field = ChunkGenerator.class.getDeclaredField("featuresPerStep");
            field.setAccessible(true);
            featuresPerStep = field;
        }
        return ((java.util.function.Supplier<List<FeatureSorter.StepFeatureData>>) featuresPerStep.get(generator)).get();
    }

    private static int rarity(PlacedFeature feature) {
        for (var modifier : feature.placement())
            if (modifier instanceof RarityFilter filter)
                return RarityFilter.CODEC.codec().encodeStart(JsonOps.INSTANCE, filter).result()
                    .map(json -> json.getAsJsonObject().get("chance").getAsInt()).orElse(-1);
        return -1;
    }

    public static Optional<Result> find(ServerLevel level, BlockPos from, Kind kind, int maxChunks) {
        var feature = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
            .get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, kind.key));
        if (feature == null) return Optional.empty();
        int chance = rarity(feature);
        if (chance <= 0) return Optional.empty();
        var generator = level.getChunkSource().getGenerator();
        int step = GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal();
        int index;
        try {
            var steps = steps(generator);
            if (step >= steps.size()) return Optional.empty();
            index = steps.get(step).indexMapping().applyAsInt(feature);
        } catch (ReflectiveOperationException | RuntimeException e) {
            SpectrobesReforged.LOGGER.warn("Cannot replay fossil site placement", e);
            return Optional.empty();
        }
        if (index < 0) return Optional.empty();

        var state = level.getChunkSource().randomState();
        var ledger = FossilSiteLedger.get(level);
        var random = new WorldgenRandom(new XoroshiroRandomSource(0L));
        var center = new ChunkPos(from);
        Result best = null;
        double bestDistance = Double.MAX_VALUE;
        int lastRing = maxChunks;
        for (int ring = 0; ring <= lastRing; ring++) {
            for (int dx = -ring; dx <= ring; dx++)
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    var site = candidate(level, generator, state, ledger, random, kind, chance, index, step,
                        center.x + dx, center.z + dz);
                    if (site == null) continue;
                    double distance = site.pos().distToCenterSqr(from.getX(), site.pos().getY(), from.getZ());
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = site;
                    }
                }
            // A nearer site can still sit in a later square ring (the corners are farther than the edges).
            if (best != null && lastRing == maxChunks) lastRing = Math.min(maxChunks, (int) Math.ceil(ring * 1.42) + 1);
        }
        return Optional.ofNullable(best);
    }

    private static Result candidate(
        ServerLevel level, ChunkGenerator generator, RandomState state, FossilSiteLedger ledger, WorldgenRandom random,
        Kind kind, int chance, int index, int step, int chunkX, int chunkZ
    ) {
        int minX = chunkX << 4, minZ = chunkZ << 4;
        // Same seeding and modifier order as the placed feature: rarity_filter, in_square, heightmap, biome.
        long decoration = random.setDecorationSeed(level.getSeed(), minX, minZ);
        random.setFeatureSeed(decoration, index, step);
        if (!(random.nextFloat() < 1.0F / chance)) return null;
        int x = random.nextInt(16) + minX, z = random.nextInt(16) + minZ;
        int radius = kind == Kind.CRATER ? 6 + random.nextInt(4) : AncientRuinsFeature.RADIUS;

        Boolean known = ledger.outcome(kind, x, z);
        if (known != null) return known ? new Result(surface(level, generator, state, x, z), true) : null;

        var origin = new BlockPos(x, generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state), z);
        if (FossilSites.element(level.getBiome(origin)) == null) return null;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int ox = -radius; ox <= radius; ox += radius)
            for (int oz = -radius; oz <= radius; oz += radius) {
                int floor = generator.getBaseHeight(x + ox, z + oz, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                int top = generator.getBaseHeight(x + ox, z + oz, Heightmap.Types.WORLD_SURFACE_WG, level, state);
                if (top > floor) return null; // water over the ground
                min = Math.min(min, floor);
                max = Math.max(max, floor);
            }
        return max - min <= kind.maxUnevenness ? new Result(origin, false) : null;
    }

    private static BlockPos surface(ServerLevel level, ChunkGenerator generator, RandomState state, int x, int z) {
        int y = level.hasChunk(x >> 4, z >> 4)
            ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
            : generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
        return new BlockPos(x, y, z);
    }
}
