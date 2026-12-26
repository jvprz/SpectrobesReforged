package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A prism cube in hand: its category colors the name, and the tooltip says what it does once placed. */
public final class PrismCubeItem extends BlockItem {

    private final PrismCube cube;

    public PrismCubeItem(Block block, PrismCube cube) {
        super(block, new Item.Properties().rarity(cube.category.rarity));
        this.cube = cube;
    }

    public PrismCube cube() {
        return cube;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String base = "tooltip.spectrobesreforged.cube.";
        lines.add(Component.translatable(base + "category",
            Component.translatable(base + "category." + cube.category.key())).withStyle(cube.category.rarity.getStyleModifier()));
        if (!cube.obtainable()) {
            lines.add(Component.translatable(base + "dormant").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable(base + cube.key()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(base + "radius", PrismCube.RADIUS).withStyle(ChatFormatting.DARK_GRAY));
        Component source = cube.advancement == null
            ? Component.translatable(base + "source.chest")
            : Component.translatable(base + "source.advancement",
                Component.translatable("advancement.spectrobesreforged." + cube.advancement + ".title"));
        lines.add(Component.translatable(base + "obtained", source).withStyle(ChatFormatting.DARK_AQUA));
    }
}
