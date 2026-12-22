package com.jvprz.spectrobesreforged.common.feature.excavation;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
@EventBusSubscriber(modid=SpectrobesReforged.MODID)
public final class ExcavationProtection {
    @SubscribeEvent public static void explosion(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos->event.getLevel().getBlockEntity(pos) instanceof ExcavationTableBlockEntity table
                &&table.hasProtectedItems());
    }
    @SubscribeEvent public static void breaking(BlockEvent.BreakEvent event) {
        if(event.getLevel().getBlockEntity(event.getPos()) instanceof ExcavationTableBlockEntity table
                &&!table.canBreak(event.getPlayer())) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.spectrobesreforged.excavation_protected"),true);
        }
    }
}
