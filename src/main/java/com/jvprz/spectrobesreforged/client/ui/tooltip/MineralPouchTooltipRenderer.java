package com.jvprz.spectrobesreforged.client.ui.tooltip;

import com.jvprz.spectrobesreforged.common.ui.tooltip.MineralPouchTooltip;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The bundle-style contents grid of a mineral pouch, drawn with the game's own bundle sprites. */
public final class MineralPouchTooltipRenderer implements ClientTooltipComponent {

    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("container/bundle/background");
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/bundle/slot");
    private static final ResourceLocation BLOCKED = ResourceLocation.withDefaultNamespace("container/bundle/blocked_slot");
    private static final int MAX_COLUMNS = 8;

    private final List<ItemStack> items;
    private final boolean full;

    public MineralPouchTooltipRenderer(MineralPouchTooltip tooltip) {
        this.items = tooltip.items();
        this.full = tooltip.full();
    }

    private int columns() {
        return Math.min(MAX_COLUMNS, Math.max(2, (int) Math.ceil(Math.sqrt(items.size() + 1.0))));
    }

    private int rows() {
        return (int) Math.ceil((items.size() + 1.0) / columns());
    }

    @Override
    public int getHeight() {
        return rows() * 20 + 2 + 4;
    }

    @Override
    public int getWidth(Font font) {
        return columns() * 18 + 2;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics g) {
        int columns = columns(), rows = rows();
        g.blitSprite(BACKGROUND, x, y, columns * 18 + 2, rows * 20 + 2);
        int index = 0;
        for (int row = 0; row < rows; row++)
            for (int column = 0; column < columns; column++, index++) {
                int sx = x + column * 18 + 1, sy = y + row * 20 + 1;
                if (index >= items.size()) {
                    g.blitSprite(full ? BLOCKED : SLOT, sx, sy, 0, 18, 20);
                    continue;
                }
                var stack = items.get(index);
                g.blitSprite(SLOT, sx, sy, 0, 18, 20);
                g.renderItem(stack, sx + 1, sy + 1, index);
                g.renderItemDecorations(font, stack, sx + 1, sy + 1);
                if (index == 0) AbstractContainerScreen.renderSlotHighlight(g, sx + 1, sy + 1, 0);
            }
    }
}
