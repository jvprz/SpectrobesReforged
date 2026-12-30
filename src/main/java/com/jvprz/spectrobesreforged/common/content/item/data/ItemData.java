package com.jvprz.spectrobesreforged.common.content.item.data;

import com.jvprz.spectrobesreforged.common.content.item.FluidFieldToolItem;
import com.jvprz.spectrobesreforged.common.content.item.FossilItem;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.content.item.MysteryStoneItem;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.content.item.RawMineralItem;
import com.jvprz.spectrobesreforged.common.registry.ModComponents;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

/**
 * Reads the mod's item data components. Items saved by older versions kept these values as loose keys in
 * {@code minecraft:custom_data}; they are read as if already converted, and converted for good the first time the
 * item is written ({@link #migrate}).
 */
public final class ItemData {

    /** Keys older versions stored in custom data. */
    static final List<String> LEGACY_KEYS = List.of(
        "Fossil", "Mineral", "MineralFamily", "ExcavationTerrain", "ExcavationRock", "Excavation",
        "ExcavationCooperative", "ExcavationCrown", "ExcavationAutomatic", "ExcavationIntegrity", "ExcavationSeconds",
        "FieldWater", "Element"
    );

    private ItemData() {}

    public static Specimen specimen(ItemStack stack) {
        return current(stack).getOrDefault(ModComponents.SPECIMEN.get(), Specimen.EMPTY);
    }

    public static ExcavationSite site(ItemStack stack) {
        return current(stack).getOrDefault(ModComponents.EXCAVATION_SITE.get(), ExcavationSite.UNKNOWN);
    }

    /** The saved board of a dig left half done, or null. */
    @Nullable
    public static CompoundTag board(ItemStack stack) {
        return current(stack).get(ModComponents.EXCAVATION_BOARD.get());
    }

    public static boolean hasBoard(ItemStack stack) {
        return board(stack) != null;
    }

    /** How this fossil or mineral came out of the table, or null if it was never excavated. */
    @Nullable
    public static ExcavationResult result(ItemStack stack) {
        return current(stack).get(ModComponents.EXCAVATION_RESULT.get());
    }

    public static boolean crowned(ItemStack stack) {
        var result = result(stack);
        return result != null && result.crown();
    }

    public static boolean cooperative(ItemStack stack) {
        var result = result(stack);
        return result != null && result.cooperative();
    }

    public static int fieldWater(ItemStack stack) {
        return current(stack).getOrDefault(ModComponents.FIELD_WATER.get(), 0);
    }

    public static String stoneElement(ItemStack stack) {
        return current(stack).getOrDefault(ModComponents.STONE_ELEMENT.get(), "");
    }

    /** The stack itself, or a converted copy if it still holds data in the old format. The stack is not changed. */
    private static ItemStack current(ItemStack stack) {
        if (!hasLegacy(stack)) return stack;
        var copy = stack.copy();
        migrate(copy);
        return copy;
    }

    private static boolean hasLegacy(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !ours(stack)) return false;
        var tag = data.getUnsafe();
        for (String key : LEGACY_KEYS) if (tag.contains(key)) return true;
        return false;
    }

    private static boolean ours(ItemStack stack) {
        var item = stack.getItem();
        return item instanceof RawFossilItem || item instanceof RawMineralItem || item instanceof FossilItem ||
            item instanceof MineralItem || item instanceof FluidFieldToolItem || item instanceof MysteryStoneItem;
    }

    /**
     * Moves the values an older version kept in custom data into their components, and removes them from custom
     * data (and custom data itself if nothing else is left). Call before changing any of these components.
     */
    public static void migrate(ItemStack stack) {
        if (!hasLegacy(stack)) return;
        var tag = stack.get(DataComponents.CUSTOM_DATA).copyTag();

        String key = tag.getString(stack.getItem() instanceof RawFossilItem ? "Fossil" : "Mineral");
        if (tag.contains("Fossil") || tag.contains("Mineral") || tag.contains("MineralFamily")) {
            var specimen = stack.getOrDefault(ModComponents.SPECIMEN.get(), Specimen.EMPTY);
            stack.set(ModComponents.SPECIMEN.get(), new Specimen(
                tag.contains("Fossil") || tag.contains("Mineral") ? key : specimen.key(),
                tag.contains("MineralFamily") ? tag.getString("MineralFamily") : specimen.family()
            ));
        }
        if (tag.contains("ExcavationTerrain") || tag.contains("ExcavationRock")) {
            var site = stack.getOrDefault(ModComponents.EXCAVATION_SITE.get(), ExcavationSite.UNKNOWN);
            stack.set(ModComponents.EXCAVATION_SITE.get(), new ExcavationSite(
                tag.contains("ExcavationTerrain") ? tag.getInt("ExcavationTerrain") : site.terrain(),
                tag.contains("ExcavationRock") ? tag.getInt("ExcavationRock") : site.rock()
            ));
        }
        if (tag.contains("Excavation")) stack.set(ModComponents.EXCAVATION_BOARD.get(), tag.getCompound("Excavation"));
        if (
            tag.contains("ExcavationIntegrity") || tag.contains("ExcavationCrown") ||
            tag.contains("ExcavationCooperative") || tag.contains("ExcavationAutomatic")
        ) stack.set(ModComponents.EXCAVATION_RESULT.get(), new ExcavationResult(
            tag.getBoolean("ExcavationCooperative"),
            tag.getBoolean("ExcavationCrown"),
            tag.getBoolean("ExcavationAutomatic"),
            tag.getInt("ExcavationIntegrity"),
            tag.getInt("ExcavationSeconds")
        ));
        if (tag.contains("FieldWater")) stack.set(ModComponents.FIELD_WATER.get(), Math.max(0, tag.getInt("FieldWater")));
        if (tag.contains("Element")) stack.set(ModComponents.STONE_ELEMENT.get(), tag.getString("Element"));

        LEGACY_KEYS.forEach(tag::remove);
        if (tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
