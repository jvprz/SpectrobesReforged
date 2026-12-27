package com.jvprz.spectrobesreforged.common.compat.jei;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.ChromaMineralItem;
import com.jvprz.spectrobesreforged.common.content.item.FossilItem;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.content.item.PrizmodItem;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMasks;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationSpecimen;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The entries the JEI plugin shows, built from the mod's registries and data. Kept free of JEI
 * classes so it can be tested without JEI installed.
 */
public final class JeiRecipes {

    private JeiRecipes() {}

    /** A raw specimen and every identified item the excavation table can reveal from it. */
    public record Excavation(ItemStack raw, List<ItemStack> results) {}

    /** A clean fossil and the species the incubator awakens from it. */
    public record Awakening(ItemStack fossil, String species) {}

    private static List<Item> modItems() {
        var items = new ArrayList<Item>();
        for (var item : BuiltInRegistries.ITEM)
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(SpectrobesReforged.MODID)) items.add(item);
        return items;
    }

    private static ItemStack item(String path) {
        return BuiltInRegistries.ITEM
            .getOptional(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, path))
            .map(ItemStack::new)
            .orElse(ItemStack.EMPTY);
    }

    /**
     * Fossil species a raw fossil of this element can reveal. On a remote client the species registry
     * is empty, so the species index synced by the server is used when it is available.
     */
    private static List<String> fossilCandidates(RawFossilItem raw) {
        String element = raw.element().name().toLowerCase(Locale.ROOT);
        var synced = SyncedGameData.index().entrySet()
            .stream()
            .filter(e -> e.getValue().element().equals(element) && ExcavationMasks.get(e.getKey()) != null)
            .map(java.util.Map.Entry::getKey)
            .sorted()
            .toList();
        return synced.isEmpty() ? raw.candidates() : synced;
    }

    public static List<Excavation> excavations() {
        var result = new ArrayList<Excavation>();
        for (var item : modItems()) {
            var raw = new ItemStack(item);
            if (!ExcavationSpecimen.accepts(raw)) continue;
            boolean fossil = item instanceof RawFossilItem;
            var keys = fossil ? fossilCandidates((RawFossilItem) item)
                : item instanceof com.jvprz.spectrobesreforged.common.content.item.MysteryStoneItem stone ? stone.possibleContents()
                : ExcavationSpecimen.candidates(raw);
            var results = keys.stream()
                .filter(key -> !key.endsWith("_s")) // S grades are never rolled for a fresh specimen.
                .map(key -> item(fossil ? key + "_fossil" : key))
                .filter(stack -> !stack.isEmpty())
                .toList();
            if (!results.isEmpty()) result.add(new Excavation(raw, results));
        }
        return result;
    }

    public static List<Awakening> awakenings() {
        var result = new ArrayList<Awakening>();
        for (var item : modItems()) {
            if (!(item instanceof FossilItem)) continue;
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (path.endsWith("_fossil")) result.add(new Awakening(new ItemStack(item), path.substring(0, path.length() - "_fossil".length())));
        }
        return result;
    }

    /** Feeding minerals (stat, training and Chroma), which get a usage page. */
    public static List<ItemStack> minerals() {
        return modItems().stream()
            .filter(item -> item instanceof MineralItem || item instanceof ChromaMineralItem)
            .map(ItemStack::new)
            .toList();
    }

    public static List<ItemStack> prizmods() {
        return modItems().stream().filter(item -> item instanceof PrizmodItem).map(ItemStack::new).toList();
    }
}
