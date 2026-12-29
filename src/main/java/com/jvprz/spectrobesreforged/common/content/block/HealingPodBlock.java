package com.jvprz.spectrobesreforged.common.content.block;

import com.jvprz.spectrobesreforged.common.content.block.entity.HealingPodBlockEntity;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Healing pod: the green pod of the original ship, as a slab. Standing on it for a second with the Prizmod and a hurt
 * team starts a short healing cycle; when it ends the whole team is healed and fainted members are revived.
 */
public final class HealingPodBlock extends BaseEntityBlock {

    public static final MapCodec<HealingPodBlock> CODEC = simpleCodec(HealingPodBlock::new);
    public static final BooleanProperty HEALING = BlockStateProperties.LIT;

    /** A slab: the player steps on it and stands in the beam. */
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 8, 16);

    public HealingPodBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HEALING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEALING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HealingPodBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.HEALING_POD.get(), HealingPodBlockEntity::serverTick);
    }
}
