package com.jvprz.spectrobesreforged.common.feature.incubator.logic;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
@EventBusSubscriber(modid=SpectrobesReforged.MODID)
public final class IncubatorProtection {
    private static IncubatorBlockEntity incubator(net.minecraft.world.level.LevelAccessor level,BlockPos pos) {
        var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof IncubatorBlock))return null;
        var foot=state.getValue(IncubatorBlock.PART)==BedPart.FOOT?pos:
                pos.relative(state.getValue(IncubatorBlock.FACING).getCounterClockWise().getOpposite());
        return level.getBlockEntity(foot) instanceof IncubatorBlockEntity block?block:null;
    }
    @SubscribeEvent public static void breaking(BlockEvent.BreakEvent event) {
        var block=incubator(event.getLevel(),event.getPos());
        if(block!=null &&!block.canBreak(event.getPlayer())) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.spectrobesreforged.incubator.busy"),true);
        }
    }
    @SubscribeEvent public static void explosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos-> {
            var block=incubator(event.getLevel(),pos);return block!=null &&block.reserved();
        });
    }
}
