package com.jvprz.spectrobesreforged.common.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The incubator is 2 pixels taller than a block, so the block right above it stays empty. A block placed there
 * goes one higher instead, like a block set on top of a slab.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class IncubatorEvents {

    private IncubatorEvents() {}

    /** Runs on both sides with the same result, so the client never shows a block that the server then removes. */
    @SubscribeEvent
    public static void placeAbove(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof BlockItem item)) return;
        Player player = event.getEntity();
        var level = event.getLevel();
        BlockPos clicked = event.getPos();
        // A plain click on the incubator itself opens it; only a sneaking click places against it.
        if (level.getBlockState(clicked).getBlock() instanceof IncubatorBlock && !player.isSecondaryUseActive()) return;

        var ctx = new BlockPlaceContext(new UseOnContext(player, event.getHand(), event.getHitVec()));
        BlockPos target = ctx.getClickedPos();
        if (!onIncubator(level, target)) return;

        event.setCanceled(true);
        BlockPos above = target.above();
        if (!level.getBlockState(above).canBeReplaced(ctx)) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        event.setCancellationResult(item.place(BlockPlaceContext.at(ctx, above, Direction.UP)));
    }

    /** Safety net for any other way of putting a block in that space. */
    @SubscribeEvent
    public static void placeOnTop(BlockEvent.EntityPlaceEvent event) {
        if (!onIncubator(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof Player player)
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.incubator.space_above"), true);
    }

    private static boolean onIncubator(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof IncubatorBlock;
    }
}
