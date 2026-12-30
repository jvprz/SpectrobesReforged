package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * An item's data components read back into the custom-data keys older versions used, so the tests written against
 * that format keep checking the same values. Values the item does not have are left out, as before.
 */
final class LegacyItemView {

    private LegacyItemView() {}

    static CompoundTag data(ItemStack stack) {
        var tag = new CompoundTag();
        var specimen = ItemData.specimen(stack);
        if (!specimen.key().isEmpty()) tag.putString(stack.getItem() instanceof RawFossilItem ? "Fossil" : "Mineral", specimen.key());
        if (!specimen.family().isEmpty()) tag.putString("MineralFamily", specimen.family());
        var site = ItemData.site(stack);
        if (site.knowsTerrain()) tag.putInt("ExcavationTerrain", site.terrain());
        if (site.knowsRock()) tag.putInt("ExcavationRock", site.rock());
        var board = ItemData.board(stack);
        if (board != null) tag.put("Excavation", board.copy());
        var result = ItemData.result(stack);
        if (result != null) {
            tag.putBoolean("ExcavationCooperative", result.cooperative());
            tag.putBoolean("ExcavationCrown", result.crown());
            tag.putBoolean("ExcavationAutomatic", result.automatic());
            tag.putInt("ExcavationIntegrity", result.integrity());
            tag.putInt("ExcavationSeconds", result.seconds());
        }
        if (ItemData.fieldWater(stack) > 0) tag.putInt("FieldWater", ItemData.fieldWater(stack));
        if (!ItemData.stoneElement(stack).isEmpty()) tag.putString("Element", ItemData.stoneElement(stack));
        return tag;
    }
}
