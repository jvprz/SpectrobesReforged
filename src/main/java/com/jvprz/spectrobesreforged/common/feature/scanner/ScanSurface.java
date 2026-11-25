package com.jvprz.spectrobesreforged.common.feature.scanner;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;

/** Projects onto the visible shape at the companion's elevation, without loading chunks. */
public final class ScanSurface {
    private ScanSurface() {}

    public static Optional<Vec3> at(LevelReader level, double x, double z, double referenceY) {
        int high = Math.min(level.getMaxBuildHeight() - 1, (int) Math.floor(referenceY) + 2);
        int low = Math.max(level.getMinBuildHeight(), (int) Math.floor(referenceY) - 6);
        for (int y = high; y >= low; y--) {
            var pos = BlockPos.containing(x, y, z);
            if (!level.hasChunkAt(pos)) return Optional.empty();
            var state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES) || state.getFluidState().isSource()) continue;
            var collision = state.getCollisionShape(level,pos);
            if (collision.isEmpty() && !state.is(Blocks.SNOW) && !state.is(BlockTags.WOOL_CARPETS)) continue;
            var shape = state.getShape(level,pos);
            var hit = shape.clip(new Vec3(x,y+1.01,z),new Vec3(x,y-.01,z),pos);
            if (hit == null) continue;
            double surface = hit.getLocation().y;
            // The illuminated face must be exposed, including when a full block sits above a slab.
            var above = BlockPos.containing(x,surface+.025,z);
            if (!above.equals(pos) && !level.getBlockState(above).getCollisionShape(level,above).isEmpty()) continue;
            return Optional.of(new Vec3(x,surface+.018,z));
        }
        return Optional.empty();
    }
}
