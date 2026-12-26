package com.jvprz.spectrobesreforged.common.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A prism cube: placed like a mob head (16 floor rotations or on a wall) and, through its block entity, acting
 * like a beacon for the players around it. Dormant cubes only glow faintly.
 */
public final class PrismCubeBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    // 0..15 are floor rotations. 16..19 face south, west, north and east.
    private static final int WALL = 16;
    private static final IntegerProperty POSE = IntegerProperty.create("pose", 0, WALL + 3);
    private static final VoxelShape FLOOR = box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape[] SIDES = {
        box(4, 4, 0, 12, 12, 8),
        box(8, 4, 4, 16, 12, 12),
        box(4, 4, 8, 12, 12, 16),
        box(0, 4, 4, 8, 12, 12)
    };

    public PrismCubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POSE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POSE);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN) return null;
        int pose = face == Direction.UP
            ? Mth.floor(context.getRotation() * 16.0F / 360.0F + 0.5F) & 15
            : WALL + face.get2DDataValue();
        return defaultBlockState().setValue(POSE, pose);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int pose = state.getValue(POSE);
        return pose < WALL ? FLOOR : SIDES[pose - WALL];
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new com.jvprz.spectrobesreforged.common.content.block.entity.PrismCubeBlockEntity(pos, state);
    }

    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
        net.minecraft.world.level.Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type
    ) {
        if (level.isClientSide || type != com.jvprz.spectrobesreforged.common.registry.ModBlockEntities.PRISM_CUBE.get()) return null;
        return (net.minecraft.world.level.block.entity.BlockEntityTicker<T>)
            (net.minecraft.world.level.block.entity.BlockEntityTicker<com.jvprz.spectrobesreforged.common.content.block.entity.PrismCubeBlockEntity>)
            com.jvprz.spectrobesreforged.common.content.block.entity.PrismCubeBlockEntity::tick;
    }

    /** Active cubes shed a few sparks; dormant ones (Delta, Zeta) stay still. */
    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        var cube = com.jvprz.spectrobesreforged.common.feature.cube.PrismCube.byId(
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath());
        if (cube == null || !cube.obtainable() || random.nextInt(3) != 0) return;
        var center = getShape(state, level, pos, CollisionContext.empty()).bounds().getCenter();
        level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
            pos.getX() + center.x + (random.nextDouble() - .5) * .5, pos.getY() + center.y + .25,
            pos.getZ() + center.z + (random.nextDouble() - .5) * .5, 0, .015, 0);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        int pose = state.getValue(POSE);
        return state.setValue(POSE, pose < WALL ? rotation.rotate(pose, WALL) : WALL + rotation.rotate(pose - WALL, 4));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        int pose = state.getValue(POSE);
        return state.setValue(POSE, pose < WALL ? mirror.mirror(pose, WALL) : WALL + mirror.mirror(pose - WALL, 4));
    }
}

