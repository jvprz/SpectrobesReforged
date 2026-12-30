package com.jvprz.spectrobesreforged.common.feature.excavation;

import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import net.minecraft.nbt.CompoundTag;
import com.jvprz.spectrobesreforged.common.content.item.*;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class ExcavationSpecimen {

    private ExcavationSpecimen() {}

    public static void appendGeology(ItemStack stack, java.util.List<net.minecraft.network.chat.Component> lines) {
        var site = ItemData.site(stack);
        var saved = ItemData.board(stack);
        if (!site.knowsTerrain() && saved == null) return;
        if (saved == null) saved = new net.minecraft.nbt.CompoundTag();
        int terrain = Math.clamp(saved.contains("Terrain") ? saved.getInt("Terrain") : site.terrainOrZero(), 0, 5);
        int rock = Math.clamp(saved.contains("Rock") ? saved.getInt("Rock") : site.rockOrZero(), 0, 4);
        lines.add(
            net.minecraft.network.chat.Component.translatable(
                "tooltip.spectrobesreforged.geology",
                net.minecraft.network.chat.Component.translatable("tooltip.spectrobesreforged.layer_" + terrain),
                net.minecraft.network.chat.Component.translatable("tooltip.spectrobesreforged.rock_" + rock)
            )
        );
    }

    public static boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof RawFossilItem || stack.getItem() instanceof RawMineralItem;
    }

    public static List<String> candidates(ItemStack stack) {
        if (stack.getItem() instanceof RawFossilItem fossil) return fossil.candidates();
        if (stack.getItem() instanceof RawMineralItem mineral) return mineral.candidates(stack);
        return List.of();
    }
}
