package com.jvprz.spectrobesreforged.common.compat.jei;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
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

/** Incubator: a clean fossil and the Child species it awakens as, in one of three colors. */
public final class AwakeningCategory implements IRecipeCategory<JeiRecipes.Awakening> {

    public static final RecipeType<JeiRecipes.Awakening> TYPE =
        RecipeType.create(SpectrobesReforged.MODID, "awakening", JeiRecipes.Awakening.class);

    private final IDrawable icon;

    public AwakeningCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(ModItems.INCUBATOR.get());
    }

    @Override
    public RecipeType<JeiRecipes.Awakening> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.spectrobesreforged.awakening");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 40;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, JeiRecipes.Awakening recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 12).setStandardSlotBackground().addItemStack(recipe.fossil());
    }

    @Override
    public void draw(JeiRecipes.Awakening recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "→", 28, 16, 0xff7f8c8d, false);
        g.blit(SpectrobeIcons.icon(recipe.species(), 0), 42, 8, 0, 0, 24, 24, 24, 24);
        g.drawString(font, SpectrobeNames.name(recipe.species(), false), 72, 8, 0xff3c3c3c, false);
        var info = SyncedGameData.index().get(recipe.species());
        if (info != null) g.drawString(
            font,
            Component.translatable("tooltip.spectrobesreforged.type." + info.element()),
            72,
            19,
            0xff7f8c8d,
            false
        );
        g.drawString(font, Component.translatable("jei.spectrobesreforged.awakening_colors"), 72, 30, 0xff7f8c8d, false);
    }
}
