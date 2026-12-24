package com.jvprz.spectrobesreforged.common.worldgen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

/**
 * Builds the fossil sites at a chosen spot, for GameTests. When the run folder has a {@code feature-previews}
 * directory, {@link #dump} also writes the built blocks there so the sites can be rendered and looked at.
 */
public final class FossilSitePreview {

    private FossilSitePreview() {}

    public static boolean ruins(WorldGenLevel level, BlockPos origin, RandomSource random, String element) {
        return AncientRuinsFeature.place(level, origin, random, element);
    }

    public static boolean crater(WorldGenLevel level, BlockPos origin, RandomSource random, int radius) {
        return MeteorCraterFeature.place(level, origin, random, radius);
    }

    /** Writes {@code x y z block} lines for every non-air block in the box around {@code center}. */
    public static void dump(WorldGenLevel level, BlockPos center, int radius, int below, int above, String name) {
        var folder = Path.of("feature-previews");
        if (!Files.isDirectory(folder)) return;
        var out = new StringBuilder();
        for (var pos : BlockPos.betweenClosed(center.offset(-radius, -below, -radius), center.offset(radius, above, radius))) {
            var state = level.getBlockState(pos);
            if (state.isAir()) continue;
            var rel = pos.subtract(center);
            out.append(rel.getX()).append(' ').append(rel.getY()).append(' ').append(rel.getZ()).append(' ')
                .append(BuiltInRegistries.BLOCK.getKey(state.getBlock())).append('\n');
        }
        try {
            Files.writeString(folder.resolve(name + ".txt"), out);
        } catch (java.io.IOException e) {
            SpectrobesReforged.LOGGER.warn("Could not write the {} preview", name, e);
        }
    }
}
