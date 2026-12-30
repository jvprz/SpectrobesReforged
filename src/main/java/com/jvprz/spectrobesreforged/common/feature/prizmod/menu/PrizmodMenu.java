package com.jvprz.spectrobesreforged.common.feature.prizmod.menu;

import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades;
import com.jvprz.spectrobesreforged.common.registry.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class PrizmodMenu extends AbstractContainerMenu {

    public PrizmodMenu(int id, Inventory inventory) {
        super(ModMenus.PRIZMOD_MENU.get(), id);
    }

    /** The player has the Prizmod screen open, may still use it and is not in the middle of a trade. */
    public static boolean inUse(ServerPlayer player) {
        return !PrizmodTrades.isTrading(player) && player.containerMenu instanceof PrizmodMenu menu && menu.stillValid(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return PrizmodAccess.canUse(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
