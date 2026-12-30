package com.jvprz.spectrobesreforged.common.worldgen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Shared pieces of the surface fossil sites (ancient ruins and meteorite craters). */
final class FossilSites {

    private FossilSites() {}

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, name));
    }

    private static final TagKey<Biome> HOT = biomes("hot"), TEMPERATE = biomes("temperate"), COLD = biomes("cold");

    static final String[] ELEMENTS = { SpectrobeType.CORONA.key(), SpectrobeType.AURORA.key(), SpectrobeType.FLASH.key() };

    /** The property of a fossil biome, or {@code null} outside them. */
    static String element(Holder<Biome> biome) {
        if (biome.is(HOT)) return "corona";
        if (biome.is(TEMPERATE)) return "aurora";
        if (biome.is(COLD)) return "flash";
        return null;
    }

    static BlockState fossilOre(String element, int y) {
        boolean deep = y < 0;
        return (switch (element) {
            case "corona" -> deep ? ModBlocks.DEEPSLATE_CORONA_FOSSIL_ORE : ModBlocks.CORONA_FOSSIL_ORE;
            case "aurora" -> deep ? ModBlocks.DEEPSLATE_AURORA_FOSSIL_ORE : ModBlocks.AURORA_FOSSIL_ORE;
            default -> deep ? ModBlocks.DEEPSLATE_FLASH_FOSSIL_ORE : ModBlocks.FLASH_FOSSIL_ORE;
        }).get().defaultBlockState();
    }

    static BlockState mineralOre(RandomSource random, int y) {
        boolean deep = y < 0;
        int roll = random.nextInt(10);
        return (roll < 4 ? (deep ? ModBlocks.DEEPSLATE_B_MINERAL_ORE : ModBlocks.B_MINERAL_ORE)
            : roll < 8 ? (deep ? ModBlocks.DEEPSLATE_A_MINERAL_ORE : ModBlocks.A_MINERAL_ORE)
            : (deep ? ModBlocks.DEEPSLATE_A_PLUS_MINERAL_ORE : ModBlocks.A_PLUS_MINERAL_ORE)).get().defaultBlockState();
    }

    /** Natural ground that a site may dig into or replace. */
    static boolean ground(BlockState state) {
        return state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) ||
            state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.SNOW_BLOCK) ||
            state.is(Blocks.CLAY) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) ||
            state.is(Blocks.PACKED_ICE) || state.is(Blocks.CALCITE);
    }

    /** Plants, snow and other soft cover that can be cleared without leaving anything floating. */
    static boolean cover(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS);
    }

    static boolean anyFluid(WorldGenLevel level, BlockPos center, int radius, int below, int above) {
        var pos = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x += 2)
            for (int z = -radius; z <= radius; z += 2)
                for (int y = -below; y <= above; y++)
                    if (!level.getFluidState(pos.setWithOffset(center, x, y, z)).isEmpty()) return true;
        return false;
    }

    /** Surface height spread over a square: sites only sit on fairly level ground. */
    static int unevenness(WorldGenLevel level, BlockPos center, int radius) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        var pos = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x += radius)
            for (int z = -radius; z <= radius; z += radius) {
                // Scan for the ground near the center's height: works during generation and in a live world alike.
                int h = center.getY() - 9;
                for (int y = center.getY() + 8; y >= center.getY() - 8; y--) {
                    var state = level.getBlockState(pos.set(center.getX() + x, y, center.getZ() + z));
                    if (!cover(state) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
                        h = y + 1;
                        break;
                    }
                }
                min = Math.min(min, h);
                max = Math.max(max, h);
            }
        return max - min;
    }

    static void chest(WorldGenLevel level, BlockPos pos, RandomSource random, String table) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        RandomizableContainer.setBlockEntityLootTable(
            level,
            random,
            pos,
            ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, table))
        );
    }
}
