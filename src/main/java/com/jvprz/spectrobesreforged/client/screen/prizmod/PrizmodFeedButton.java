package com.jvprz.spectrobesreforged.client.screen.prizmod;

import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One row of the feeding list: a mineral from the player's inventory with its name and count. */
public final class PrizmodFeedButton extends Button {

    public static final int WIDTH = 156, HEIGHT = 20;

    private final Font font;
    private final Supplier<ItemStack> stack;

    public PrizmodFeedButton(Font font, int x, int y, Supplier<ItemStack> stack, OnPress onPress) {
        super(x, y, WIDTH, HEIGHT, PrizmodUi.text("feed"), onPress, DEFAULT_NARRATION);
        this.font = font;
        this.stack = stack;
    }

    /** The mineral this row offers, or empty when the row is past the end of the list. */
    public ItemStack stack() {
        return stack.get();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        var item = stack();
        g.fill(getX(), getY(), getX() + width, getY() + height, isHoveredOrFocused() ? 0xff3b5865 : 0xff293d48);
        g.renderItem(item, getX() + 2, getY() + 2);
        g.drawString(
            font,
            Language.getInstance().getVisualOrder(font.substrByWidth(item.getHoverName(), 104)),
            getX() + 23,
            getY() + 6,
            0xffe5edf0,
            false
        );
        g.drawString(font, Component.literal("×" + item.getCount()), getX() + 132, getY() + 6, 0xff9dc8db, false);
    }
}
