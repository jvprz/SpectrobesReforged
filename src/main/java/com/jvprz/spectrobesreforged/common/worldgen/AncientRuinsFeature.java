package com.jvprz.spectrobesreforged.common.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Half-buried ruins: a cracked floor, broken pillars crowned with the three properties' symbols, an altar with
 * a chest buried under it, and fossil ores of the local property hidden around. Placed on the surface of a
 * fossil biome; skipped on steep or wet ground.
 */
public final class AncientRuinsFeature extends Feature<NoneFeatureConfiguration> {

    static final int RADIUS = 4, CHEST_DEPTH = 3;

    public AncientRuinsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        String element = FossilSites.element(level.getBiome(origin));
        boolean placed = element != null && place(level, origin, context.random(), element);
        FossilSiteLedger.record(level, FossilSiteLocator.Kind.RUINS, origin, placed);
        return placed;
    }

    static BlockState symbol(String element) {
        return switch (element) {
            case "corona" -> Blocks.ORANGE_GLAZED_TERRACOTTA.defaultBlockState();
            case "aurora" -> Blocks.LIME_GLAZED_TERRACOTTA.defaultBlockState();
            default -> Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA.defaultBlockState();
        };
    }

    private static BlockState brick(RandomSource random) {
        int roll = random.nextInt(10);
        return (roll < 4 ? Blocks.STONE_BRICKS : roll < 7 ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS).defaultBlockState();
    }

    /** Builds the ruins with {@code origin} as the first air block above the ground at its center. */
    static boolean place(WorldGenLevel level, BlockPos origin, RandomSource random, String element) {
        if (FossilSites.unevenness(level, origin, RADIUS) > 2 || FossilSites.anyFluid(level, origin, RADIUS, 2, 1)) return false;
        int floorY = origin.getY() - 1;
        var pos = new BlockPos.MutableBlockPos();

        // Cracked floor flush with the ground, gaps where the earth has taken it back.
        for (int x = -RADIUS; x <= RADIUS; x++)
            for (int z = -RADIUS; z <= RADIUS; z++) {
                boolean corner = Math.abs(x) == RADIUS && Math.abs(z) == RADIUS;
                if (corner || random.nextFloat() < 0.22F) continue;
                pos.set(origin.getX() + x, floorY, origin.getZ() + z);
                level.setBlock(pos, brick(random), Block.UPDATE_CLIENTS);
                for (int y = 1; y <= 3; y++) {
                    pos.setY(floorY + y);
                    if (FossilSites.cover(level.getBlockState(pos))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                // Fill any hollow just under the floor so nothing hangs over a gap.
                for (int y = 1; y <= 2; y++) {
                    pos.setY(floorY - y);
                    if (level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }

        // Four broken pillars; three still carry the property symbols, the local one on the tallest.
        int[][] corners = { { -3, -3 }, { 3, -3 }, { -3, 3 }, { 3, 3 } };
        int broken = random.nextInt(4), local = (broken + 1 + random.nextInt(3)) % 4;
        String[] others = new String[2];
        int o = 0;
        for (var e : FossilSites.ELEMENTS) if (!e.equals(element)) others[o++] = e;
        o = 0;
        for (int i = 0; i < 4; i++) {
            int height = i == broken ? 1 + random.nextInt(2) : i == local ? 4 : 2 + random.nextInt(2);
            pos.set(origin.getX() + corners[i][0], floorY, origin.getZ() + corners[i][1]);
            level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int y = 1; y <= height; y++) {
                pos.setY(floorY + y);
                level.setBlock(pos, y == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : brick(random), Block.UPDATE_CLIENTS);
            }
            pos.setY(floorY + height + 1);
            if (i == broken) {
                level.setBlock(pos, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), Block.UPDATE_CLIENTS);
            } else {
                level.setBlock(pos, symbol(i == local ? element : others[o++]), Block.UPDATE_CLIENTS);
            }
        }

        // A fallen pillar drum lying on the floor.
        var fall = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        var start = origin.offset(fall.getStepX() * 2 + fall.getClockWise().getStepX() * 2, 0, fall.getStepZ() * 2 + fall.getClockWise().getStepZ() * 2);
        for (int i = 0; i < 2 + random.nextInt(2); i++) {
            var block = start.relative(fall.getClockWise(), i);
            if (FossilSites.cover(level.getBlockState(block)) && !level.getBlockState(block.below()).isAir())
                level.setBlock(block, brick(random), Block.UPDATE_CLIENTS);
        }

        // The altar, and the chest buried beneath it.
        level.setBlock(origin, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.above(), symbol(element), Block.UPDATE_CLIENTS);
        level.setBlock(origin.below(), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        var chest = origin.below(1 + CHEST_DEPTH);
        for (int y = 2; y < 1 + CHEST_DEPTH; y++) level.setBlock(origin.below(y), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (var side : Direction.values()) {
            var around = chest.relative(side);
            if (side != Direction.UP && !FossilSites.ground(level.getBlockState(around)))
                level.setBlock(around, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        FossilSites.chest(level, chest, random, "chests/ancient_ruins_" + element);

        // Fossils of the local property buried around the ruins.
        int fossils = 3 + random.nextInt(3), placed = 0;
        for (int attempt = 0; attempt < 24 && placed < fossils; attempt++) {
            pos.set(
                origin.getX() + random.nextInt(2 * RADIUS + 1) - RADIUS,
                floorY - 2 - random.nextInt(5),
                origin.getZ() + random.nextInt(2 * RADIUS + 1) - RADIUS
            );
            if (pos.equals(chest) || !FossilSites.ground(level.getBlockState(pos))) continue;
            level.setBlock(pos, FossilSites.fossilOre(element, pos.getY()), Block.UPDATE_CLIENTS);
            placed++;
        }
        return true;
    }
}
