package com.jvprz.spectrobesreforged.common.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** An ore that bursts into coloured dust when broken; each kind says which colour and how much. */
public abstract class DustOreBlock extends Block {

    protected DustOreBlock(Properties properties) {
        super(properties);
    }

    /** Colour of the dust for this block. */
    protected abstract Vector3f dustColor(BlockState state);

    /** How many dust motes it gives off. */
    protected int dustCount(BlockState state) {
        return 8;
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean experience) {
        super.spawnAfterBreak(state, level, pos, tool, experience);
        // One packet: the client spreads the dust over the block.
        level.sendParticles(new DustParticleOptions(dustColor(state), 1f), pos.getX() + .5, pos.getY() + .5,
            pos.getZ() + .5, dustCount(state), .35, .35, .35, 0);
    }
}
