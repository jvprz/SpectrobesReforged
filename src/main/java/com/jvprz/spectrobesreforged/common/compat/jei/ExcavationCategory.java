package com.jvprz.spectrobesreforged.common.compat.jei;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Excavation table: a raw specimen and every identified item it may reveal (one per excavation). */
public final class ExcavationCategory implements IRecipeCategory<JeiRecipes.Excavation> {

    public static final RecipeType<JeiRecipes.Excavation> TYPE =
        RecipeType.create(SpectrobesReforged.MODID, "excavation", JeiRecipes.Excavation.class);
    private static final int COLUMNS = 5, SLOT = 18, OUTPUT_X = 50;

    private final IDrawable icon;

    public ExcavationCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(ModItems.EXCAVATION_TABLE.get());
    }

    @Override
    public RecipeType<JeiRecipes.Excavation> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.spectrobesreforged.excavation");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return OUTPUT_X + COLUMNS * SLOT + 2;
    }

    @Override
    public int getHeight() {
        return 3 * SLOT + 12;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, JeiRecipes.Excavation recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 19).setStandardSlotBackground().addItemStack(recipe.raw());
        for (int i = 0; i < recipe.results().size(); i++)
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1 + (i % COLUMNS) * SLOT, 1 + (i / COLUMNS) * SLOT)
                .setStandardSlotBackground()
                .addItemStack(recipe.results().get(i));
    }

    @Override
    public void draw(JeiRecipes.Excavation recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "→", 30, 23, 0xff7f8c8d, false);
        g.drawString(font, Component.translatable("jei.spectrobesreforged.excavation_one_of"), 0, getHeight() - 9, 0xff7f8c8d, false);
    }
}
