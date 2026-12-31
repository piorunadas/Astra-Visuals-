package com.astravisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public final class AstraClickGuiScreen extends Screen {
    private enum Page { HUD, TARGET, KILL, THEME, PROFILES }
    private Page page = Page.HUD;
    private TextFieldWidget profileField;
    private String status = "Choose a section";
    private int panelX, panelY, panelW = 430, panelH = 286;
    private long openedAt = System.currentTimeMillis();

    public AstraClickGuiScreen() {
        super(Text.literal("ASTRA VISUALS"));
    }

    @Override
    protected void init() {
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        if (page == Page.PROFILES) {
            profileField = new TextFieldWidget(textRenderer, panelX + 18, panelY + 145, 394, 20, Text.literal("Profile code"));
            profileField.setMaxLength(12000);
            profileField.setPlaceholder(Text.literal("Paste ASTRA1 profile code here"));
            addDrawableChild(profileField);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        float progress = Math.min(1f, (System.currentTimeMillis() - openedAt) / 180f);
        int slide = (int)((1f - progress) * 18);
        int x = panelX, y = panelY + slide;
        ctx.fill(x, y, x + panelW, y + panelH, 0xF0110D1C);
        ctx.fill(x, y, x + panelW, y + 3, 0xFF9B6BFF);
        ctx.fill(x, y + 40, x + panelW, y + 41, 0xFF403252);
        ctx.drawText(textRenderer, "ASTRA VISUALS", x + 18, y + 14, 0xFFB99BFF, false);
        ctx.drawText(textRenderer, "1.21.11  /  PURPLE CLIENT", x + 285, y + 16, 0xFFB9AFCB, false);

        String[] tabs = {"HUD", "TARGET", "KILL FX", "THEME", "PROFILES"};
        int tx = x + 14;
        for (String tab : tabs) {
            int w = tab.equals("PROFILES") ? 78 : 72;
            boolean selected = page.name().equals(tab.replace(" ", "").replace("KILLFX", "KILL"));
            ctx.fill(tx, y + 52, tx + w - 4, y + 76, selected ? 0xFF6844A0 : 0xFF292238);
            ctx.drawCenteredTextWithShadow(textRenderer, tab, tx + (w - 4) / 2, y + 60,
                    selected ? 0xFFFFFFFF : 0xFFB9AFCB);
            tx += w;
        }

        int contentY = y + 91;
        switch (page) {
            case HUD -> drawHudPage(ctx, x, contentY);
            case TARGET -> drawTargetPage(ctx, x, contentY);
            case KILL -> drawKillPage(ctx, x, contentY);
            case THEME -> drawThemePage(ctx, x, contentY);
            case PROFILES -> drawProfilePage(ctx, x, contentY);
        }
        ctx.drawText(textRenderer, status, x + 18, y + panelH - 22, 0xFFBBA6E7, false);
        ctx.drawText(textRenderer, "J  •  CLOSE", x + panelW - 92, y + panelH - 22, 0xFF8F829F, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawHudPage(DrawContext ctx, int x, int y) {
        int col = 0;
        for (int i = 0; i < AstraVisualsClient.MODULES.length; i++) {
            String module = AstraVisualsClient.MODULES[i];
            int bx = x + 18 + (i % 2) * 198;
            int by = y + (i / 2) * 34;
            boolean on = AstraVisualsClient.config.enabled.getOrDefault(module, true);
            drawButton(ctx, bx, by, 184, 26, module, on);
        }
        drawButton(ctx, x + 18, y + 166, 184, 26, "HUD MASTER", AstraVisualsClient.config.hudEnabled);
        drawButton(ctx, x + 216, y + 166, 184, 26, "OPEN HUD EDITOR", false);
        ctx.drawText(textRenderer, "Toggle modules here. Use HUD EDITOR to drag each item.", x + 18, y + 205, 0xFFB9AFCB, false);
    }

    private void drawTargetPage(DrawContext ctx, int x, int y) {
        drawButton(ctx, x + 18, y, 184, 26, "TARGET VISUALS", AstraVisualsClient.config.targetVisuals);
        drawButton(ctx, x + 216, y, 184, 26, "STYLE: " + AstraVisualsClient.TARGET_STYLES[AstraVisualsClient.config.targetStyleIndex], false);
        drawButton(ctx, x + 18, y + 36, 184, 26, "SIZE: " + AstraVisualsClient.config.targetSize, false);
        drawButton(ctx, x + 216, y + 36, 184, 26, "OPACITY: " + AstraVisualsClient.config.targetOpacity + "%", false);
        drawButton(ctx, x + 18, y + 72, 184, 26, "SPEED: " + AstraVisualsClient.config.targetSpeed, false);
        ctx.drawText(textRenderer, "Visual appears around the crosshair while a living entity is targeted.", x + 18, y + 120, 0xFFB9AFCB, false);
    }

    private void drawKillPage(DrawContext ctx, int x, int y) {
        drawButton(ctx, x + 18, y, 184, 26, "KILL EFFECTS", AstraVisualsClient.config.killEffects);
        drawButton(ctx, x + 216, y, 184, 26, "EFFECT: " + AstraVisualsClient.KILL_EFFECTS[AstraVisualsClient.config.killEffectIndex], false);
        ctx.drawText(textRenderer, "Client-side particle burst when the tracked target dies.", x + 18, y + 48, 0xFFB9AFCB, false);
        ctx.drawText(textRenderer, "Dino Chomp, Wing Launch, Purple Burst, Portal Rift,", x + 18, y + 68, 0xFFB9AFCB, false);
        ctx.drawText(textRenderer, "Lightning, Pixel Dissolve, Cloud Pop and Totem Spark.", x + 18, y + 86, 0xFFB9AFCB, false);
    }

    private void drawThemePage(DrawContext ctx, int x, int y) {
        drawButton(ctx, x + 18, y, 184, 26, "PURPLE", AstraVisualsClient.config.accentColor == 0x9B6BFF);
        drawButton(ctx, x + 216, y, 184, 26, "CYAN", AstraVisualsClient.config.accentColor == 0x54D6FF);
        drawButton(ctx, x + 18, y + 36, 184, 26, "PINK", AstraVisualsClient.config.accentColor == 0xFF70C8);
        drawButton(ctx, x + 216, y + 36, 184, 26, "GREEN", AstraVisualsClient.config.accentColor == 0x69E6A6);
        drawButton(ctx, x + 18, y + 72, 184, 26, "OPACITY -", false);
        drawButton(ctx, x + 216, y + 72, 184, 26, "OPACITY +", false);
        ctx.drawText(textRenderer, "Accent color and HUD panel opacity are saved automatically.", x + 18, y + 120, 0xFFB9AFCB, false);
    }

    private void drawProfilePage(DrawContext ctx, int x, int y) {
        ctx.drawText(textRenderer, "Export creates a shareable code with HUD toggles, positions and colors.", x + 18, y + 4, 0xFFB9AFCB, false);
        ctx.drawText(textRenderer, "Paste a code below, then choose IMPORT.", x + 18, y + 24, 0xFFB9AFCB, false);
        drawButton(ctx, x + 18, y + 130, 184, 26, "COPY PROFILE CODE", false);
        drawButton(ctx, x + 216, y + 130, 184, 26, "IMPORT PROFILE", false);
    }

    private void drawButton(DrawContext ctx, int x, int y, int w, int h, String label, boolean on) {
        int color = on ? 0xFF6844A0 : 0xFF292238;
        ctx.fill(x, y, x + w, y + h, color);
        ctx.fill(x, y, x + 2, y + h, on ? 0xFFB99BFF : 0xFF594A6B);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 9, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int x = panelX, y = panelY;
        int tabY = y + 52;
        if (mouseY >= tabY && mouseY <= tabY + 26) {
            int relative = (int)mouseX - (x + 14);
            if (relative < 72) page = Page.HUD;
            else if (relative < 144) page = Page.TARGET;
            else if (relative < 216) page = Page.KILL;
            else if (relative < 288) page = Page.THEME;
            else page = Page.PROFILES;
            clearAndInit();
            return true;
        }
        int cy = y + 91;
        switch (page) {
            case HUD -> clickHud(mouseX, mouseY, x, cy);
            case TARGET -> clickTarget(mouseX, mouseY, x, cy);
            case KILL -> clickKill(mouseX, mouseY, x, cy);
            case THEME -> clickTheme(mouseX, mouseY, x, cy);
            case PROFILES -> clickProfiles(mouseX, mouseY, x, cy);
        }
        return super.mouseClicked(click, doubled);
    }

    private void clickHud(double mx, double my, int x, int y) {
        for (int i = 0; i < AstraVisualsClient.MODULES.length; i++) {
            int bx = x + 18 + (i % 2) * 198, by = y + (i / 2) * 34;
            if (inside(mx,my,bx,by,184,26)) {
                String module = AstraVisualsClient.MODULES[i];
                AstraVisualsClient.config.enabled.put(module, !AstraVisualsClient.config.enabled.getOrDefault(module,true));
                save();
                return;
            }
        }
        if (inside(mx,my,x+18,y+166,184,26)) {
            AstraVisualsClient.config.hudEnabled = !AstraVisualsClient.config.hudEnabled; save();
        } else if (inside(mx,my,x+216,y+166,184,26)) {
            client.setScreen(new HudEditorScreen());
        }
    }

    private void clickTarget(double mx,double my,int x,int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx,my,x+18,y,184,26)) c.targetVisuals = !c.targetVisuals;
        else if (inside(mx,my,x+216,y,184,26)) c.targetStyleIndex = (c.targetStyleIndex+1)%AstraVisualsClient.TARGET_STYLES.length;
        else if (inside(mx,my,x+18,y+36,184,26)) c.targetSize = c.targetSize >= 56 ? 12 : c.targetSize+8;
        else if (inside(mx,my,x+216,y+36,184,26)) c.targetOpacity = c.targetOpacity >= 100 ? 30 : c.targetOpacity+10;
        else if (inside(mx,my,x+18,y+72,184,26)) c.targetSpeed = c.targetSpeed >= 10 ? 1 : c.targetSpeed+1;
        save();
    }

    private void clickKill(double mx,double my,int x,int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx,my,x+18,y,184,26)) c.killEffects = !c.killEffects;
        else if (inside(mx,my,x+216,y,184,26)) c.killEffectIndex = (c.killEffectIndex+1)%AstraVisualsClient.KILL_EFFECTS.length;
        save();
    }

    private void clickTheme(double mx,double my,int x,int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx,my,x+18,y,184,26)) c.accentColor = 0x9B6BFF;
        else if (inside(mx,my,x+216,y,184,26)) c.accentColor = 0x54D6FF;
        else if (inside(mx,my,x+18,y+36,184,26)) c.accentColor = 0xFF70C8;
        else if (inside(mx,my,x+216,y+36,184,26)) c.accentColor = 0x69E6A6;
        else if (inside(mx,my,x+18,y+72,184,26)) c.opacity = Math.max(20,c.opacity-10);
        else if (inside(mx,my,x+216,y+72,184,26)) c.opacity = Math.min(100,c.opacity+10);
        save();
    }

    private void clickProfiles(double mx,double my,int x,int y) {
        if (inside(mx,my,x+18,y+130,184,26)) {
            String code = AstraVisualsClient.exportProfile();
            client.keyboard.setClipboard(code);
            status = "Profile code copied to clipboard";
        } else if (inside(mx,my,x+216,y+130,184,26)) {
            boolean ok = profileField != null && AstraVisualsClient.importProfile(profileField.getText());
            status = ok ? "Profile imported successfully" : "Invalid ASTRA1 profile code";
        }
    }

    private boolean inside(double mx,double my,int x,int y,int w,int h) {
        return mx >= x && mx <= x+w && my >= y && my <= y+h;
    }

    private void save() { AstraVisualsClient.saveConfig(); }

    @Override
    public boolean charTyped(CharInput input) {
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.isEscape()) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        AstraVisualsClient.saveConfig();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
