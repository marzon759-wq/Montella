package com.krolasyon.shadowpet.compat;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen that dims the world and draws its own panel under the buttons (Forge 1.20.1). */
public abstract class BaseScreen extends Screen {
    protected BaseScreen(Component title) { super(title); }

    /** drawn behind the buttons */
    protected abstract void drawPanel(GuiGraphics g, int mx, int my, float pt);

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        drawPanel(g, mx, my, pt);
        super.render(g, mx, my, pt);
    }
}
