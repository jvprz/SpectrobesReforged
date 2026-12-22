package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Excavation tool names, the order of the tool rail and their icons. */
public final class ExcavationTools {

    private ExcavationTools() {}

    /** Translation and texture keys, indexed by {@code ExcavationPuzzle} tool id. */
    public static final String[] NAMES = {
        "drill",
        "blower",
        "fine",
        "heavy",
        "recovery",
        "piton",
        "fire",
        "water",
        "blower_s",
        "vacuum",
        "solvent",
        "sonic",
        "giga",
        "blast",
    };

    /** Tool ids shown on the rail, five per column. */
    public static final int[] RAIL = { 0, 1, 4, 5, 6, 7, 8, 9, 12, 13 };

    private static final ResourceLocation[] ICONS = new ResourceLocation[NAMES.length];

    static {
        for (int id = 0; id < NAMES.length; id++) ICONS[id] = ResourceLocation.fromNamespaceAndPath(
            SpectrobesReforged.MODID,
            "textures/item/excavation/" + NAMES[id] + ".png"
        );
    }

    public static Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.excavation." + key, args);
    }

    /** The same editable sprite is used by the inventory item and its table button. */
    public static void drawIcon(GuiGraphics g, int id, int x, int y) {
        if (id < 0 || id >= ICONS.length) return;
        g.blit(ICONS[id], x, y, 0, 0, 16, 16, 16, 16);
    }
}
