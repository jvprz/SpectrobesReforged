package com.jvprz.spectrobesreforged.common.compat.jei;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.progression.ChapterOne;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import java.util.ArrayList;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

/**
 * Optional JEI integration: excavation results, fossil awakening and how minerals and the Prizmod
 * are used. Only loaded by JEI; the mod never references this class itself.
 */
@JeiPlugin
public final class SpectrobesJeiPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ExcavationCategory(gui), new AwakeningCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(ExcavationCategory.TYPE, JeiRecipes.excavations());
        registration.addRecipes(AwakeningCategory.TYPE, JeiRecipes.awakenings());
        for (var mineral : JeiRecipes.minerals()) {
            // The page repeats the mineral's own effect lines below how to feed it.
            var lines = new ArrayList<Component>();
            lines.add(Component.translatable("jei.spectrobesreforged.mineral_info"));
            mineral.getItem().appendHoverText(mineral, Item.TooltipContext.EMPTY, lines, TooltipFlag.NORMAL);
            lines.removeIf(line -> line.getString().isBlank());
            registration.addItemStackInfo(mineral, lines.toArray(Component[]::new));
        }
        registration.addItemStackInfo(JeiRecipes.prizmods(), Component.translatable("jei.spectrobesreforged.prizmod_info"));
    }

    /** JEI hides what Chapter 1 cannot hand out yet, like the creative tabs do. */
    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        var hidden = new ArrayList<net.minecraft.world.item.ItemStack>();
        for (String id : ChapterOne.UNAVAILABLE)
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.jvprz.spectrobesreforged.SpectrobesReforged.MODID, id)
            ).ifPresent(item -> hidden.add(item.getDefaultInstance()));
        if (!hidden.isEmpty())
            runtime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, hidden);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.EXCAVATION_TABLE.get(), ExcavationCategory.TYPE);
        ModItems.INCUBATORS.values().forEach(item -> registration.addRecipeCatalyst(item.get(), AwakeningCategory.TYPE));
    }
}
