package com.jvprz.spectrobesreforged.common.content.block;

import com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class IncubatorBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<IncubatorBlock> CODEC = simpleCodec(IncubatorBlock::new);

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** Both halves stand 18 pixels tall, a little over a block, like their model. */
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 18, 16);

    /** The foot half, which holds the block entity, for either half of the incubator. */
    public static BlockPos getFootPos(BlockPos pos, BlockState state) {
        if (state.getValue(PART) == BedPart.FOOT) {
            return pos;
        }

        Direction left = state.getValue(FACING).getCounterClockWise();
        return pos.relative(left.getOpposite());
    }

    private BlockPos getHeadPos(BlockPos footPos, BlockState state) {
        Direction left = state.getValue(FACING).getCounterClockWise();
        return footPos.relative(left);
    }

    private void updatePoweredState(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) {
            return;
        }

        BlockPos footPos = getFootPos(pos, state);
        BlockPos headPos = getHeadPos(footPos, state);

        BlockState footState = level.getBlockState(footPos);
        BlockState headState = level.getBlockState(headPos);

        if (!footState.is(this)) {
            return;
        }

        boolean powered = level.hasNeighborSignal(footPos) || level.hasNeighborSignal(headPos);

        if (footState.getValue(POWERED) != powered) {
            level.setBlock(footPos, footState.setValue(POWERED, powered), Block.UPDATE_ALL);
        }

        if (headState.is(this) && headState.getValue(POWERED) != powered) {
            level.setBlock(headPos, headState.setValue(POWERED, powered), Block.UPDATE_ALL);
        }
    }

    /**
     * Faces things can hang on (buttons, levers, torches): the sides and back, never the front screen or the top.
     * A full block with the front pixel cut away except two thin edges keeps the side faces whole, while the front
     * and top faces stay incomplete.
     */
    private static final java.util.Map<Direction, VoxelShape> SUPPORT = java.util.Map.of(
        Direction.NORTH, Shapes.or(Block.box(0, 0, 0, 16, 16, 15), Block.box(0, 0, 15, 1, 16, 16), Block.box(15, 0, 15, 16, 16, 16)),
        Direction.SOUTH, Shapes.or(Block.box(0, 0, 1, 16, 16, 16), Block.box(0, 0, 0, 1, 16, 1), Block.box(15, 0, 0, 16, 16, 1)),
        Direction.WEST, Shapes.or(Block.box(0, 0, 0, 15, 16, 16), Block.box(15, 0, 0, 16, 16, 1), Block.box(15, 0, 15, 16, 16, 16)),
        Direction.EAST, Shapes.or(Block.box(1, 0, 0, 16, 16, 16), Block.box(0, 0, 0, 1, 16, 1), Block.box(0, 0, 15, 1, 16, 16))
    );

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        // The front faces the player who placed it, against FACING; leave a gap there so nothing attaches.
        return SUPPORT.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    public IncubatorBlock(Properties props) {
        super(props);
        this.registerDefaultState(
            this.stateDefinition
                .any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, BedPart.FOOT)
                .setValue(POWERED, false)
        );
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(PART) == BedPart.HEAD) {
            return null;
        }

        return new IncubatorBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos[] halves = placement(ctx);
        if (halves == null) return null;
        BedPart part = halves[0].equals(ctx.getClickedPos()) ? BedPart.FOOT : BedPart.HEAD;
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(PART, part);
    }

    /**
     * Where an incubator placed with this context goes, as {foot, head}, or null when there is no room.
     * The head goes to the player's left; when that is blocked the incubator slides right, so the clicked block becomes the head.
     */
    @Nullable
    public static BlockPos[] placement(BlockPlaceContext ctx) {
        Direction left = ctx.getHorizontalDirection().getCounterClockWise();
        BlockPos clicked = ctx.getClickedPos();
        for (BlockPos foot : new BlockPos[] {clicked, clicked.relative(left.getOpposite())}) {
            BlockPos head = foot.relative(left);
            if (fits(ctx, foot) && fits(ctx, head)) return new BlockPos[] {foot, head};
        }
        return null;
    }

    /** A half fits where the block and the one above it can be replaced: the model sticks out 2 pixels on top. */
    private static boolean fits(BlockPlaceContext ctx, BlockPos pos) {
        Level level = ctx.getLevel();
        return level.getWorldBorder().isWithinBounds(pos)
            && pos.getY() < level.getMaxBuildHeight() - 1
            && level.getBlockState(pos).canBeReplaced(ctx)
            && level.getBlockState(pos.above()).canBeReplaced(ctx);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(PART) == BedPart.FOOT) {
            BlockEntity blockEntity = level.getBlockEntity(pos);

            if (blockEntity instanceof IncubatorBlockEntity incubator) {
                Containers.dropContents(level, pos, incubator);
                level.updateNeighbourForOutputSignal(pos, this);
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void setPlacedBy(
        Level level,
        BlockPos pos,
        BlockState state,
        @Nullable net.minecraft.world.entity.LivingEntity placer,
        ItemStack stack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (level.isClientSide) return;

        // Place the other half: the head to the left of the foot, or the foot to the right of the head.
        Direction left = state.getValue(FACING).getCounterClockWise();
        boolean foot = state.getValue(PART) == BedPart.FOOT;
        BlockPos otherPos = pos.relative(foot ? left : left.getOpposite());
        level.setBlock(otherPos, state.setValue(PART, foot ? BedPart.HEAD : BedPart.FOOT).setValue(POWERED, false), Block.UPDATE_ALL);
        updatePoweredState(level, pos, state);
    }

    @Override
    public BlockState updateShape(
        BlockState state,
        Direction dir,
        BlockState neighbor,
        LevelAccessor level,
        BlockPos pos,
        BlockPos neighborPos
    ) {
        BedPart part = state.getValue(PART);
        Direction facing = state.getValue(FACING);
        Direction left = facing.getCounterClockWise();

        Direction expectedDir = part == BedPart.FOOT ? left : left.getOpposite();

        if (dir == expectedDir) {
            if (!neighbor.is(this) || neighbor.getValue(PART) == part) {
                return Blocks.AIR.defaultBlockState();
            }
        }

        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    protected void neighborChanged(
        BlockState state,
        Level level,
        BlockPos pos,
        Block neighborBlock,
        BlockPos neighborPos,
        boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);

        updatePoweredState(level, pos, state);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide) {
            return super.playerWillDestroy(level, pos, state, player);
        }

        BedPart part = state.getValue(PART);
        Direction facing = state.getValue(FACING);
        Direction left = facing.getCounterClockWise();

        BlockPos footPos = part == BedPart.FOOT ? pos : pos.relative(left.getOpposite());
        BlockPos headPos = part == BedPart.FOOT ? pos.relative(left) : pos;

        if (player.isCreative()) {
            level.setBlock(footPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            level.setBlock(headPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            return state;
        }

        if (part == BedPart.HEAD) {
            level.destroyBlock(footPos, true, player);
        } else {
            level.setBlock(headPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }

        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART, POWERED);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hitResult
    ) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockPos footPos = getFootPos(pos, state);
        BlockState footState = level.getBlockState(footPos);

        BlockEntity blockEntity = level.getBlockEntity(footPos);
        boolean energized = footState.is(this) && blockEntity instanceof IncubatorBlockEntity be && be.isEnergized();

        if (!energized) {
            player.displayClientMessage(
                Component.translatable("message.spectrobesreforged.incubator.no_energy"),
                false
            );

            return InteractionResult.CONSUME;
        }

        if (blockEntity instanceof IncubatorBlockEntity incubator && player instanceof ServerPlayer serverPlayer) {
            if(incubator.claim(serverPlayer))serverPlayer.openMenu(incubator);
            else serverPlayer.displayClientMessage(Component.translatable("message.spectrobesreforged.incubator.busy"),true);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level,
        BlockState state,
        BlockEntityType<T> blockEntityType
    ) {
        if (level.isClientSide) {
            return null;
        }

        if (state.getValue(PART) != BedPart.FOOT) {
            return null;
        }

        if (blockEntityType != ModBlockEntities.INCUBATOR.get()) {
            return null;
        }

        return (BlockEntityTicker<T>) (BlockEntityTicker<IncubatorBlockEntity>) IncubatorBlockEntity::tick;
    }
}
