package com.jvprz.spectrobesreforged.client.feature.team;

import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** A half-size icon of the custom part a team member wears, drawn over a corner of its portrait. */
public final class PartBadge {

    private PartBadge() {}

    /** {@code x} and {@code y} are the top-left of the 8x8 badge. */
    public static void render(GuiGraphics g, String partId, int x, int y) {
        if (partId == null || partId.isEmpty() || !ModMineralLoot.LOOT.containsKey(partId)) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 200);
        g.pose().scale(.5F, .5F, 1F);
        g.renderItem(new ItemStack(ModMineralLoot.LOOT.get(partId).get()), 0, 0);
        g.pose().popPose();
    }
}
