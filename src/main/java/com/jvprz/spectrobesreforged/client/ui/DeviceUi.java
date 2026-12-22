package com.jvprz.spectrobesreforged.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class DeviceUi {

    public static final int EDGE = 0xff486575;
    public static final int TEXT = 0xffdcebf1;
    public static final int ACCENT = 0xff83d7d4;

    private DeviceUi() {}

    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xff0d171f);
        g.fillGradient(x, y, x + w, y + h, 0xff293e4a, 0xff17252f);
        g.renderOutline(x, y, w, h, EDGE);
    }

    public static Button button(Font font, Component label, int x, int y, int w, int h, Button.OnPress action) {
        return new Button(x, y, w, h, label, action, narration -> narration.get()) {
            @Override
            protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                int edge = !active ? 0xff354a55 : isHoveredOrFocused() ? ACCENT : EDGE;
                g.fill(getX(), getY(), getX() + width, getY() + height, edge);
                g.fillGradient(
                    getX() + 1,
                    getY() + 1,
                    getX() + width - 1,
                    getY() + height - 1,
                    active ? 0xff304b58 : 0xff23333d,
                    0xff172830
                );
                g.drawCenteredString(
                    font,
                    font.plainSubstrByWidth(getMessage().getString(), width - 6),
                    getX() + width / 2,
                    getY() + (height - 8) / 2,
                    active ? TEXT : 0xff8296a2
                );
            }
        };
    }
}
