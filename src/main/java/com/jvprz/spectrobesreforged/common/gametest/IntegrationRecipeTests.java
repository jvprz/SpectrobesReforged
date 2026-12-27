package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.compat.jei.JeiRecipes;
import com.jvprz.spectrobesreforged.common.content.item.FossilItem;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the optional JEI plugin lists must match the real registries. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class IntegrationRecipeTests {

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void jeiListsEveryExcavationAwakeningAndMineral(GameTestHelper helper) {
        var excavations = JeiRecipes.excavations();
        int rawItems = 0;
        for (var item : BuiltInRegistries.ITEM)
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(SpectrobesReforged.MODID)
                && (item instanceof RawFossilItem || item instanceof com.jvprz.spectrobesreforged.common.content.item.RawMineralItem
                    || item instanceof com.jvprz.spectrobesreforged.common.content.item.MysteryStoneItem))
                rawItems++;
        helper.assertTrue(excavations.size() == rawItems, "Every raw specimen has an excavation entry: " + excavations.size() + "/" + rawItems);
        for (var recipe : excavations) {
            helper.assertFalse(recipe.results().isEmpty(), "Excavation without results: " + recipe.raw());
            if (recipe.raw().getItem() instanceof RawFossilItem raw)
                for (var result : recipe.results())
                    helper.assertTrue(
                        result.getItem() instanceof FossilItem fossil && fossil.getType() == raw.element(),
                        "A raw " + raw.element() + " fossil only reveals fossils of its element, not " + result
                    );
        }
        var cRaw = excavations.stream().filter(r -> r.raw().is(ModItems.RAW_C_MINERAL.get())).findFirst().orElseThrow();
        helper.assertTrue(cRaw.results().size() == 3, "A raw C mineral reveals one C mineral of each element");

        var awakenings = JeiRecipes.awakenings();
        helper.assertTrue(awakenings.size() == ModItems.FOSSILS.size(), "Every clean fossil has an awakening entry");
        helper.assertTrue(
            awakenings.stream().anyMatch(a -> a.fossil().is(ModItems.KOMAINU_FOSSIL.get()) && a.species().equals("komainu")),
            "The Komainu fossil awakens a Komainu"
        );

        var minerals = JeiRecipes.minerals();
        helper.assertTrue(minerals.stream().anyMatch(s -> s.is(ModItems.POWER_C.get())), "Stat minerals get an info page");
        helper.assertTrue(minerals.stream().anyMatch(s -> s.is(ModItems.CHROMA_0.get())), "Chroma gets an info page");
        helper.assertTrue(JeiRecipes.prizmods().size() == ModItems.PRIZMODS.size(), "Every Prizmod color gets an info page");
        helper.succeed();
    }
}
