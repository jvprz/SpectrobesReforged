package com.jvprz.spectrobesreforged.common.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A rare meteorite crater: a bowl lined with scorched alien rock around an obsidian core, fossils of all three
 * properties and good mineral ores in its walls, and scraps of a ship's hull with a half-buried chest on the rim.
 */
public final class MeteorCraterFeature extends Feature<NoneFeatureConfiguration> {

    public MeteorCraterFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        if (FossilSites.element(level.getBiome(origin)) == null) {
            FossilSiteLedger.record(level, FossilSiteLocator.Kind.CRATER, origin, false);
            return false;
        }
        var random = context.random();
        boolean placed = place(level, origin, random, 6 + random.nextInt(4));
        FossilSiteLedger.record(level, FossilSiteLocator.Kind.CRATER, origin, placed);
        return placed;
    }

    private static BlockState lining(RandomSource random) {
        int roll = random.nextInt(20);
        return (roll < 10 ? Blocks.BLACKSTONE : roll < 13 ? Blocks.BASALT : roll < 15 ? Blocks.TUFF : roll < 17 ? Blocks.MAGMA_BLOCK
            : roll < 19 ? Blocks.COARSE_DIRT : Blocks.GRAVEL).defaultBlockState();
    }

    private static BlockState ejecta(RandomSource random) {
        int roll = random.nextInt(4);
        return (roll < 2 ? Blocks.COARSE_DIRT : roll == 2 ? Blocks.GRAVEL : Blocks.BLACKSTONE).defaultBlockState();
    }

    /** Clears soft cover and tree parts above a column so the carved crater is open to the sky. */
    private static void clearAbove(WorldGenLevel level, BlockPos.MutableBlockPos pos, int fromY, int toY) {
        for (int y = fromY; y <= toY; y++) {
            pos.setY(y);
            var state = level.getBlockState(pos);
            if (!state.isAir() && (FossilSites.cover(state) || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || FossilSites.ground(state)))
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Builds a crater of {@code radius} with {@code origin} as the first air block above the ground at its center. */
    static boolean place(WorldGenLevel level, BlockPos origin, RandomSource random, int radius) {
        int depth = 3 + random.nextInt(2);
        int reach = (int) Math.ceil(radius * 1.45);
        if (FossilSites.unevenness(level, origin, radius) > 4 || FossilSites.anyFluid(level, origin, reach, depth + 2, 2)) return false;
        int surface = origin.getY() - 1;
        var pos = new BlockPos.MutableBlockPos();
        var walls = new java.util.ArrayList<BlockPos>();

        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double d = Math.sqrt(x * x + z * z) / radius;
                pos.set(origin.getX() + x, surface, origin.getZ() + z);
                if (d < 1) {
                    int bottom = surface - (int) Math.round(depth * (1 - d * d)) - 1;
                    clearAbove(level, pos, bottom + 1, surface + 6);
                    pos.setY(bottom);
                    level.setBlock(pos, lining(random), Block.UPDATE_CLIENTS);
                    walls.add(pos.immutable());
                    pos.setY(bottom - 1);
                    if (random.nextFloat() < 0.5F || level.getBlockState(pos).isAir()) level.setBlock(pos, lining(random), Block.UPDATE_CLIENTS);
                } else if (d < 1.2) {
                    // A raised rim of thrown-up ground.
                    clearAbove(level, pos, surface + 1, surface + 6);
                    if (random.nextFloat() < 0.85F) {
                        pos.setY(surface + 1);
                        level.setBlock(pos, ejecta(random), Block.UPDATE_CLIENTS);
                    }
                } else if (d < 1.45 && random.nextFloat() < 0.18F) {
                    pos.setY(surface + 1);
                    if (FossilSites.cover(level.getBlockState(pos))) {
                        clearAbove(level, pos, surface + 1, surface + 2);
                        pos.setY(surface + 1);
                        level.setBlock(pos, ejecta(random), Block.UPDATE_CLIENTS);
                    }
                }
            }

        // The meteorite core, sunk into the floor.
        var core = origin.atY(surface - depth);
        level.setBlock(core, Blocks.CRYING_OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (var side : Direction.values())
            if (side != Direction.DOWN && random.nextFloat() < (side == Direction.UP ? 1F : 0.7F))
                level.setBlock(core.relative(side), Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(core.above(2), random.nextBoolean() ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);

        // Fossils of every property and good minerals in the scorched walls.
        java.util.Collections.shuffle(walls, new java.util.Random(random.nextLong()));
        int index = 0;
        for (var element : FossilSites.ELEMENTS)
            for (int i = 0; i < 2 && index < walls.size(); i++, index++) {
                var wall = walls.get(index);
                level.setBlock(wall, FossilSites.fossilOre(element, wall.getY()), Block.UPDATE_CLIENTS);
            }
        for (int i = 0; i < 4 && index < walls.size(); i++, index++) {
            var wall = walls.get(index);
            level.setBlock(wall, FossilSites.mineralOre(random, wall.getY()), Block.UPDATE_CLIENTS);
        }

        // Ship wreckage on the rim, and a chest half-buried beside it.
        var side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        var wreck = origin.relative(side, radius + 1).atY(surface + 1);
        level.setBlock(wreck.below(), Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(wreck, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(wreck.above(), Blocks.LIGHTNING_ROD.defaultBlockState(), Block.UPDATE_CLIENTS);
        var plate = wreck.relative(side.getClockWise());
        level.setBlock(plate, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true), Block.UPDATE_CLIENTS);
        level.setBlock(plate.below(), Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        var scrap = origin.relative(side.getOpposite(), radius).relative(side.getCounterClockWise(), 2).atY(surface + 1);
        if (FossilSites.cover(level.getBlockState(scrap))) level.setBlock(scrap, Blocks.CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
        var chest = wreck.relative(side.getCounterClockWise()).below();
        FossilSites.chest(level, chest, random, "chests/meteor_crater");
        if (level.getBlockState(chest.below()).isAir()) level.setBlock(chest.below(), Blocks.BLACKSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }
}
