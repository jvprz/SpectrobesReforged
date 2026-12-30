package com.jvprz.spectrobesreforged.common.content.block;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

public class FossilOreBlock extends DustOreBlock {

    private final SpectrobeType type;

    public SpectrobeType type() {
        return type;
    }

    public FossilOreBlock(SpectrobeType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    protected Vector3f dustColor(BlockState state) {
        return switch (type) {
            case CORONA -> new Vector3f(1.0f, 0.1f, 0.1f); // red
            case AURORA -> new Vector3f(0.1f, 1.0f, 0.3f); // green
            case FLASH -> new Vector3f(0.2f, 0.6f, 1.0f); // blue
        };
    }

    @Override
    protected int dustCount(BlockState state) {
        return 12;
    }
}
