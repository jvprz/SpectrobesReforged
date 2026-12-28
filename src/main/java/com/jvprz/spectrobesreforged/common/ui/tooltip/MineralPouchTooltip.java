package com.jvprz.spectrobesreforged.common.ui.tooltip;

import java.util.List;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** The contents grid of a mineral pouch's tooltip. */
public record MineralPouchTooltip(List<ItemStack> items, boolean full) implements TooltipComponent {}
