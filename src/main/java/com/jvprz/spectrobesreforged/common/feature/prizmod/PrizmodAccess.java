package com.jvprz.spectrobesreforged.common.feature.prizmod;

import com.jvprz.spectrobesreforged.common.compat.OptionalEquipment;
import com.jvprz.spectrobesreforged.common.content.item.PrizmodItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PrizmodAccess {

    private PrizmodAccess() {}

    public static boolean hasEquipped(Player player) {
        return OptionalEquipment.hasPrizmod(player);
    }

    /**
     * The player carries a Prizmod: equipped or anywhere in the inventory. Without one the HUD hides and no
     * Spectrobe can be out; the boxes and team live on the player, so nothing is lost until it comes back.
     */
    public static boolean carries(Player player) {
        if (hasEquipped(player)) return true;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) if (
            player.getInventory().getItem(slot).getItem() instanceof PrizmodItem
        ) return true;
        return false;
    }

    public static boolean canUse(Player player) {
        return player.isAlive() && !player.isSpectator() && carries(player);
    }

    public static void open(ServerPlayer player) {
        if (player.containerMenu != player.inventoryMenu) return;
        if (!canUse(player)) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.prizmod.required"), true);
            return;
        }
        PrizmodSync.sync(player);
        player.openMenu(new PrizmodMenuProvider());
    }
}
