package com.jvprz.spectrobesreforged.client.screen.excavation;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;

/**
 * A hologram tool box on the excavation rail. The selected tool gets a bright rim; a tool another player holds is
 * framed in that player's colour and dimmed; tools reserved for the table's owner are faded with an amber padlock.
 */
public final class ExcavationToolButton extends Button {

    public static final int SIZE = 24;

    private final int id;
    private final IntSupplier selected;
    private final IntUnaryOperator busyColor;
    private final IntPredicate ownerOnly;

    /**
     * @param selected the currently selected tool id
     * @param busyColor colour of the player holding a tool, or 0 when nobody else does
     * @param ownerOnly whether a tool is reserved for the table owner and this player is not them
     */
    public ExcavationToolButton(int x, int y, int id, IntSupplier selected, IntUnaryOperator busyColor,
            IntPredicate ownerOnly, OnPress onPress) {
        super(x, y, SIZE, SIZE, ExcavationTools.text(ExcavationTools.NAMES[id]), onPress, DEFAULT_NARRATION);
        this.id = id;
        this.selected = selected;
        this.busyColor = busyColor;
        this.ownerOnly = ownerOnly;
    }

    public int tool() {
        return id;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int x = getX(),
            y = getY();
        boolean chosen = id == selected.getAsInt();
        boolean locked = ownerOnly.test(id);
        int busy = busyColor.applyAsInt(id);
        ExcavationHolo.box(g, x, y);
        if (chosen) ExcavationHolo.rim(g, x, y, SIZE, SIZE, ExcavationHolo.HI);
        else if (isHoveredOrFocused() && active) ExcavationHolo.rim(g, x, y, SIZE, SIZE, 0xc0d6fff5);
        float alpha = locked ? .45F : !active ? .55F : 1F;
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
        ExcavationTools.drawIcon(g, id, x + 4, y + 4);
        g.setColor(1, 1, 1, 1);
        if (busy != 0) {
            g.fill(x + 2, y + 2, x + SIZE - 2, y + SIZE - 2, 0x820a282e);
            ExcavationHolo.rim(g, x + 1, y + 1, SIZE - 2, SIZE - 2, busy);
        }
        if (locked) ExcavationHolo.padlock(g, x + SIZE - 10, y + SIZE - 12);
    }
}
