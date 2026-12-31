package com.astravisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class AstraClickGuiScreen extends Screen {
    private static final int PURPLE = 0xFF9B6BFF;
    private static final int PANEL = 0xF0181424;

    public AstraClickGuiScreen() {
        super(Text.literal("ASTRA VISUALS"));
    }

    @Override
    protected void init() {
        int panelWidth = 250;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - 150) / 2;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("HUD: " + (AstraVisualsClient.isHudEnabled() ? "ON" : "OFF")),
                button -> {
                    boolean next = !AstraVisualsClient.isHudEnabled();
                    AstraVisualsClient.setHudEnabled(next);
                    button.setMessage(Text.literal("HUD: " + (next ? "ON" : "OFF")));
                }
        ).dimensions(left + 25, top + 55, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("CLOSE"),
                button -> this.close()
        ).dimensions(left + 25, top + 95, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int panelWidth = 250;
        int panelHeight = 150;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        context.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        context.fill(left, top, left + panelWidth, top + 3, PURPLE);
        context.drawCenteredTextWithShadow(this.textRenderer, "ASTRA VISUALS", this.width / 2, top + 17, PURPLE);
        context.drawCenteredTextWithShadow(this.textRenderer, "PURPLE EDITION  |  0.1.0", this.width / 2, top + 34, 0xFFD8C9FF);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
