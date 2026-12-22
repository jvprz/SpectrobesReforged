package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;

/** A rounded tool slot on the excavation rail; highlights the selected tool and tools in use by others. */
public final class ExcavationToolButton extends Button {

    public static final int SIZE = 26;

    private final int id;
    private final IntSupplier selected;
    private final IntPredicate busy;

    /**
     * @param selected the currently selected tool id
     * @param busy whether another player is using a tool
     */
    public ExcavationToolButton(int x, int y, int id, IntSupplier selected, IntPredicate busy, OnPress onPress) {
        super(x, y, SIZE, SIZE, ExcavationTools.text(ExcavationTools.NAMES[id]), onPress, DEFAULT_NARRATION);
        this.id = id;
        this.selected = selected;
        this.busy = busy;
    }

    public int tool() {
        return id;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int x = getX(),
            y = getY();
        boolean chosen = id == selected.getAsInt();
        int rim = chosen ? 0xff81e6c1 : isHoveredOrFocused() ? 0xffd5ddd8 : 0xff626d70;
        if (id == ExcavationPuzzle.BLAST && !chosen) rim = 0xffb87562;
        g.fill(x + 3, y, x + 23, y + 26, rim);
        g.fill(x, y + 3, x + 26, y + 23, rim);
        g.fill(x + 3, y + 2, x + 23, y + 24, 0xff202c32);
        g.fill(x + 2, y + 3, x + 24, y + 23, 0xff202c32);
        g.fill(x + 4, y + 4, x + 22, y + 22, chosen ? 0xff31534e : 0xff354149);
        ExcavationTools.drawIcon(g, id, x + 5, y + 5);
        if (!active) g.fill(x + 3, y + 3, x + 23, y + 23, 0x99202a30);
        if (busy.test(id)) g.renderOutline(x + 1, y + 1, 24, 24, 0xffe39767);
    }
}
