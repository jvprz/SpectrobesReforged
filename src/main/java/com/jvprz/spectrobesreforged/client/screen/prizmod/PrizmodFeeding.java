package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem;
import com.jvprz.spectrobesreforged.common.content.item.SerumItem;
import com.jvprz.spectrobesreforged.common.network.C2SFeedSpectrobe;
import com.jvprz.spectrobesreforged.common.network.C2SMoveSpectrobe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What the Prizmod screen can feed or heal with, and where a dragged Spectrobe goes on the team row. */
public final class PrizmodFeeding {

    /** An item to use: in inventory slot {@code slot}, or at {@code pouchIndex} inside the pouch there. */
    public record Source(int slot, int pouchIndex, ItemStack stack) {
        public boolean inPouch() {
            return pouchIndex != C2SFeedSpectrobe.INVENTORY;
        }
    }

    /** Minerals and serums the player carries, found in one pass over the inventory. */
    public record Supplies(List<Source> minerals, List<Source> serums) {
        public static final Supplies NONE = new Supplies(List.of(), List.of());
    }

    private PrizmodFeeding() {}

    /** Minerals in the inventory and inside its pouches, and serums in the inventory. */
    public static Supplies scan(@Nullable Player player) {
        if (player == null) return Supplies.NONE;
        var minerals = new ArrayList<Source>();
        var serums = new ArrayList<Source>();
        for (int i = 0; i < 36; i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof MineralItem) minerals.add(new Source(i, C2SFeedSpectrobe.INVENTORY, stack));
            else if (stack.getItem() instanceof MineralPouchItem) {
                var inside = MineralPouchItem.items(stack);
                for (int j = 0; j < inside.size(); j++)
                    if (inside.get(j).getItem() instanceof MineralItem) minerals.add(new Source(i, j, inside.get(j)));
            }
            if (stack.getItem() instanceof SerumItem) serums.add(new Source(i, C2SFeedSpectrobe.INVENTORY, stack));
        }
        return new Supplies(List.copyOf(minerals), List.copyOf(serums));
    }

    /**
     * Where a Spectrobe dropped on the team row or the box goes: a box Spectrobe into the team slot it lands on
     * (swapping with the one there), team members swap places, and a team member dropped on the box goes back to
     * storage. Null when the drop does nothing (a Child, its own slot, or nowhere).
     *
     * @param teamSlot the team slot under the cursor, or -1
     * @param overBox  whether the cursor is over the box grid
     */
    @Nullable
    public static C2SMoveSpectrobe drop(PrizmodHit hit, int teamSlot, boolean overBox) {
        if (hit == null || hit.type() == PrizmodHit.BABY) return null;
        if (teamSlot >= 0) {
            if (hit.entry().stage().equalsIgnoreCase("CHILD") || (hit.type() == PrizmodHit.TEAM && hit.index() == teamSlot)) return null;
            return new C2SMoveSpectrobe(hit.type(), hit.index(), PrizmodHit.TEAM, teamSlot, hit.entry().id());
        }
        if (hit.type() == PrizmodHit.TEAM && overBox)
            return new C2SMoveSpectrobe(PrizmodHit.TEAM, hit.index(), PrizmodHit.BOX, Integer.MAX_VALUE, hit.entry().id());
        return null;
    }
}
