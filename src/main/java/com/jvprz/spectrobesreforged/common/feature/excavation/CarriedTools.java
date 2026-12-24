package com.jvprz.spectrobesreforged.common.feature.excavation;

import com.jvprz.spectrobesreforged.common.registry.ModItems;
import net.minecraft.world.entity.player.Player;

/**
 * The excavation table lends its basic tools to everyone, but the advanced ones (Blower S, Vacuum, Giga and
 * Blast, which only excavator villagers sell) only work while the player carries the real item.
 */
public final class CarriedTools {

    private CarriedTools() {}

    /** The field item a table tool needs, or {@code null} when the table always provides it. */
    public static String requiredItem(int tool) {
        return switch (tool) {
            case ExcavationPuzzle.BLOWER_S -> "blower_s";
            case ExcavationPuzzle.VACUUM -> "vacuum";
            case ExcavationPuzzle.GIGA -> "giga";
            case ExcavationPuzzle.BLAST -> "blast";
            default -> null;
        };
    }

    public static boolean available(Player player, int tool) {
        String item = requiredItem(tool);
        if (item == null || player.isCreative()) return true;
        var wanted = ModItems.EXCAVATION_TOOLS.get(item).get();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) if (inventory.getItem(slot).is(wanted)) return true;
        return false;
    }
}
