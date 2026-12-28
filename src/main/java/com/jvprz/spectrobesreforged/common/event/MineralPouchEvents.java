package com.jvprz.spectrobesreforged.common.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Minerals picked up from the ground go into the player's mineral pouches first. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class MineralPouchEvents {

    private MineralPouchEvents() {}

    @SubscribeEvent
    public static void pickup(ItemEntityPickupEvent.Pre event) {
        var player = event.getPlayer();
        var entity = event.getItemEntity();
        var stack = entity.getItem();
        if (player.level().isClientSide || player.isSpectator() || event.canPickup().isFalse()) return;
        if (!MineralPouchItem.accepts(stack)) return;
        // Same rules as a normal pickup: no delay left, and not reserved for someone else.
        if (!event.canPickup().isTrue() &&
            (entity.hasPickUpDelay() || (entity.getTarget() != null && !entity.getTarget().equals(player.getUUID()))))
            return;
        var item = stack.getItem();
        int moved = MineralPouchItem.absorb(player, stack);
        if (moved <= 0) return;
        player.take(entity, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(item), moved);
        // The rest (if any) goes on to the inventory as usual; the stack is shrunk in place, never replaced.
        if (stack.isEmpty()) {
            entity.discard();
            event.setCanPickup(TriState.FALSE);
        }
    }
}
