package com.jvprz.spectrobesreforged.common.content.block;

import com.jvprz.spectrobesreforged.common.feature.mineral.MineralTier;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

public class MineralOreBlock extends DustOreBlock {

    private final MineralTier tier;

    public MineralOreBlock(MineralTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public MineralTier tier() {
        return tier;
    }

    @Override
    protected Vector3f dustColor(BlockState state) {
        return switch (tier) {
            case C -> new Vector3f(1.0f, 0.9f, 0.1f); // yellow
            case B -> new Vector3f(0.2f, 1.0f, 0.3f); // green
            case A -> new Vector3f(1.0f, 0.2f, 0.7f); // pink
            case A_PLUS -> new Vector3f(0.7f, 0.2f, 1.0f); // purple
        };
    }

    /** Better grades burst brighter. */
    @Override
    protected int dustCount(BlockState state) {
        return switch (tier) {
            case C -> 8;
            case B -> 10;
            case A -> 12;
            case A_PLUS -> 16;
        };
    }
}
