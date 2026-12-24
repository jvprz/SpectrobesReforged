package com.jvprz.spectrobesreforged.common.content.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Metalium, Marble and Titanium: bought from excavators with minerals, and spent with them on advanced tools. */
public final class TradeMaterialItem extends Item {

    public TradeMaterialItem() {
        super(new Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.spectrobesreforged.trade_material"));
    }
}
