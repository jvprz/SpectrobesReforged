package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * A mineral the companion fetched and holds in its main hand: it waits near the owner, feeds itself
 * after a while, can be taken by the owner, and is dropped for the owner if the companion is removed.
 */
final class CompanionCarry {

    private final SpectrobeEntity mob;
    /** Ticks waited next to the owner; {@code -1} once feeding had no effect, so it is kept for pickup. */
    private int wait;
    private int nextAffection;

    CompanionCarry(SpectrobeEntity mob) {
        this.mob = mob;
    }

    void resetWait() {
        wait = 0;
    }

    /** True at most every two seconds: throttles the happy reaction to petting and refused pickups. */
    boolean affectionReady() {
        if (mob.tickCount < nextAffection) return false;
        nextAffection = mob.tickCount + 40;
        return true;
    }

    void tick() {
        if (!mob.hasCarriedMineral()) {
            wait = 0;
            return;
        }
        if (mob.isRangePaused() || !Config.livingCompanions() || !Config.fetchMinerals() || wait < 0) return;
        var owner = MineralFetch.linkedOwner(mob);
        if (owner == null || mob.distanceToSqr(owner) > 9 || PrizmodTrades.isTrading(owner)) return;
        if (++wait < Config.mineralPatienceTicks()) return;
        var food = mob.getMainHandItem().copyWithCount(1);
        var mineral = (MineralItem) food.getItem();
        if (mineral.feedTo(owner, mob.entryId(), food, mob)) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            wait = 0;
        } else wait = -1; // No effect: keep it for retrieval instead of destroying it or spamming retries.
    }

    boolean claim(ServerPlayer player) {
        if (
            !mob.hasCarriedMineral() ||
            mob.getOwner().map(p -> !p.getUUID().equals(player.getUUID())).orElse(true) ||
            mob.distanceToSqr(player) > 16
        ) return false;
        wait = 0;
        var copy = mob.getMainHandItem().copy();
        // A mineral pouch with room takes it first.
        if (MineralPouchItem.absorb(player, copy) > 0) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, copy.copy());
            if (copy.isEmpty()) {
                mob.playSound(ModSounds.MINERAL_DELIVERY.get(), .34F, 1F);
                MineralFetch.react(mob, true);
                return true;
            }
        }
        boolean room = player.getInventory().getFreeSlot() >= 0;
        for (int i = 0; i < 36 && !room; i++) {
            var slot = player.getInventory().getItem(i);
            room = ItemStack.isSameItemSameComponents(slot, copy) && slot.getCount() < slot.getMaxStackSize();
        }
        if (!room || !player.getInventory().add(copy)) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.carried_inventory_full"), true);
            if (affectionReady()) MineralFetch.react(mob, true);
            return false;
        }
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        wait = 0;
        player.getInventory().setChanged();
        mob.playSound(ModSounds.MINERAL_DELIVERY.get(), .34F, 1F);
        MineralFetch.react(mob, true);
        return true;
    }

    /** Drops the carried mineral where the companion was, reserved for its owner for a moment. */
    void dropForOwner(UUID owner) {
        if (!mob.hasCarriedMineral()) return;
        var stack = mob.getMainHandItem().copy();
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        var dropped = new ItemEntity(mob.level(), mob.getX(), mob.getY() + .2, mob.getZ(), stack);
        dropped.setTarget(owner);
        dropped.setPickUpDelay(10);
        mob.level().addFreshEntity(dropped);
    }

    void save(CompoundTag tag) {
        tag.putInt("CarriedMineralWait", wait);
    }

    void load(CompoundTag tag) {
        wait = Math.clamp(tag.getInt("CarriedMineralWait"), -1, 6000);
    }
}
