package com.astravisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.util.Identifier;

public final class AstraClickGuiScreen extends Screen {
    private enum Page { HUD, TARGET, EFFECTS, PERFORMANCE, THEME, STYLE, PROFILES }
    private Page page = Page.HUD;
    private TextFieldWidget profileField;
    private String status = "Ready  •  settings save automatically";
    private int panelX, panelY, panelW = 540, panelH = 520;
    private String selectedModule;
    private long openedAt = System.currentTimeMillis();

    public AstraClickGuiScreen() { super(Text.literal("ASTRA VISUALS")); }

    private int accent() { return 0xFF000000 | (AstraVisualsClient.config.accentColor & 0xFFFFFF); }
    private int accentSoft() { return withAlpha(accent(), 65); }
    private int withAlpha(int color, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF); }
    private int panel() { return withAlpha(0xFF100D19, AstraVisualsClient.config.opacity * 255 / 100); }
    private int surface() { return 0xE91A1625; }
    private int surfaceHover() { return 0xFF292238; }
    private int textMuted() { return 0xFFB8AEC8; }

    @Override
    protected void init() {
        panelX = Math.max(8, (width - panelW) / 2);
        panelY = Math.max(8, (height - panelH) / 2);
        if (page == Page.PROFILES) {
            profileField = new TextFieldWidget(textRenderer, panelX + 144, panelY + 205, 370, 22, Text.literal("Profile code"));
            profileField.setMaxLength(12000);
            profileField.setPlaceholder(Text.literal("Paste ASTRA1 profile code here"));
            addDrawableChild(profileField);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        float progress = Math.min(1f, (System.currentTimeMillis() - openedAt) / 190f);
        int slide = (int)((1f - progress) * 13);
        int x = panelX, y = panelY + slide;
        int a = accent();
        ctx.fill(0, 0, width, height, 0x6605000B);
        ctx.fill(x + 4, y + 5, x + panelW + 4, y + panelH + 5, 0x55000000);
        ctx.fill(x, y, x + panelW, y + panelH, panel());
        ctx.fill(x, y, x + panelW, y + 3, a);
        ctx.fill(x, y + 3, x + 116, y + panelH, 0xE90D0A14);
        ctx.fill(x + 116, y + 3, x + 117, y + panelH, 0x553F3450);

        drawText(ctx, "ASTRA", x + 18, y + 17, a, true);
        drawText(ctx, "VISUALS", x + 55, y + 17, 0xFFFFFFFF, true);
        drawText(ctx, "CLIENT  /  1.21.11", x + 18, y + 34, textMuted(), false);
        ctx.fill(x + 14, y + 52, x + 101, y + 53, 0x554E405F);

        drawNav(ctx, x, y, mouseX, mouseY);
        if (selectedModule == null) drawHeader(ctx, x + 136, y + 20);
        else {
            drawText(ctx, "MODULE SETTINGS", x + 136, y + 20, 0xFFFFFFFF, true);
            drawText(ctx, selectedModule + " · right-clicked module", x + 136, y + 37, textMuted(), false);
        }
        int contentX = x + 136;
        int contentY = y + 83;
        if (selectedModule != null) drawModuleSettings(ctx, contentX, contentY);
        else switch (page) {
            case HUD -> drawHudPage(ctx, contentX, contentY);
            case TARGET -> drawTargetPage(ctx, contentX, contentY);
            case EFFECTS -> drawEffectsPage(ctx, contentX, contentY);
            case PERFORMANCE -> drawPerformancePage(ctx, contentX, contentY);
            case THEME -> drawThemePage(ctx, contentX, contentY);
            case STYLE -> drawCustomPage(ctx, contentX, contentY);
            case PROFILES -> drawProfilePage(ctx, contentX, contentY);
        }
        ctx.fill(x + 136, y + panelH - 34, x + panelW - 16, y + panelH - 33, 0x443F3450);
        drawText(ctx, status, x + 144, y + panelH - 23, textMuted(), false);
        drawText(ctx, "J  /  ESC", x + panelW - 78, y + panelH - 23, a, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawText(DrawContext ctx, String value, int x, int y, int color, boolean shadow) {
        ctx.drawText(textRenderer, Text.literal(value).setStyle(Style.EMPTY.withFont(new net.minecraft.text.StyleSpriteSource.Font(AstraVisualsClient.selectedFont()))), x, y, color, shadow);
    }
    private void drawCentered(DrawContext ctx, String value, int x, int y, int color) {
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal(value).setStyle(Style.EMPTY.withFont(new net.minecraft.text.StyleSpriteSource.Font(AstraVisualsClient.selectedFont()))), x, y, color);
    }

    private void drawNav(DrawContext ctx, int x, int y, int mx, int my) {
        String[] names = {"HUD", "TARGET", "EFFECTS", "PERF", "THEME", "STYLE", "PROFILES"};
        String[] hints = {"Interface", "Target display", "Visual effects", "FPS & rendering", "Colors & style", "Glint, fonts, skies", "Share settings"};
        Page[] pages = Page.values();
        for (int i = 0; i < pages.length; i++) {
            int by = y + 64 + i * 39;
            boolean selected = page == pages[i];
            boolean hover = inside(mx, my, x + 10, by, 96, 36);
            if (selected || hover) ctx.fill(x + 10, by, x + 106, by + 36, selected ? accentSoft() : surfaceHover());
            if (selected) ctx.fill(x + 10, by + 4, x + 12, by + 32, accent());
            drawText(ctx, names[i], x + 20, by + 7, selected ? 0xFFFFFFFF : textMuted(), selected);
            drawText(ctx, hints[i], x + 20, by + 20, selected ? 0xFFE9DFFF : 0xFF82788F, false);
        }
        drawText(ctx, "ASTRA VISUALS", x + 17, y + panelH - 47, textMuted(), false);
        drawText(ctx, "LOCAL CONFIG", x + 17, y + panelH - 34, 0xFF766B82, false);
    }

    private void drawHeader(DrawContext ctx, int x, int y) {
        String title = switch (page) {
            case HUD -> "HUD ELEMENTS";
            case TARGET -> "TARGET DISPLAY";
            case EFFECTS -> "VISUAL EFFECTS";
            case PERFORMANCE -> "PERFORMANCE";
            case THEME -> "APPEARANCE";
            case STYLE -> "CUSTOM STYLE";
            case PROFILES -> "PROFILES";
        };
        String subtitle = switch (page) {
            case HUD -> "Choose what appears on your screen and arrange it.";
            case TARGET -> "Customize the marker and health panel for your target.";
            case EFFECTS -> "Tune hit feedback and cosmetic elimination effects.";
            case PERFORMANCE -> "Reduce ASTRA rendering work to help frame time.";
            case THEME -> "Pick an accent. The entire menu updates instantly.";
            case STYLE -> "Glint, typefaces, sky presets and orbiting stars.";
            case PROFILES -> "Export or import your ASTRA configuration.";
        };
        drawText(ctx, title, x, y, 0xFFFFFFFF, true);
        drawText(ctx, subtitle, x, y + 17, textMuted(), false);
    }

    private void drawHudPage(DrawContext ctx, int x, int y) {
        String[] modules = AstraVisualsClient.MODULES;
        int columns = 3;
        int cardW = 120;
        for (int i = 0; i < modules.length; i++) {
            int bx = x + (i % columns) * 129;
            int by = y + (i / columns) * 31;
            drawToggle(ctx, bx, by, cardW, 25, modules[i], AstraVisualsClient.config.enabled.getOrDefault(modules[i], true));
        }
        int actionsY = y + ((modules.length + columns - 1) / columns) * 31 + 8;
        drawButton(ctx, x, actionsY, 185, 27, "MASTER HUD", AstraVisualsClient.config.hudEnabled, true);
        drawButton(ctx, x + 194, actionsY, 185, 27, "OPEN HUD EDITOR  ↗", false, false);
        drawText(ctx, "Tip: drag HUD widgets in the editor. Positions are saved automatically.", x, actionsY + 42, textMuted(), false);
    }

    private void drawTargetPage(DrawContext ctx, int x, int y) {
        var c = AstraVisualsClient.config;
        drawToggle(ctx, x, y, 185, 27, "TARGET VISUALS", c.targetVisuals);
        drawButton(ctx, x + 194, y, 185, 27, "STYLE  ·  " + AstraVisualsClient.TARGET_STYLES[c.targetStyleIndex], false, false);
        drawButton(ctx, x, y + 38, 185, 27, "SIZE  ·  " + c.targetSize, false, false);
        drawButton(ctx, x + 194, y + 38, 185, 27, "OPACITY  ·  " + c.targetOpacity + "%", false, false);
        drawButton(ctx, x, y + 76, 185, 27, "ROTATION SPEED  ·  " + c.targetSpeed, false, false);
        drawToggle(ctx, x, y + 112, 185, 26, "ORBIT STARS ON TARGET", c.orbitStarsEnabled);
        drawButton(ctx, x + 194, y + 112, 185, 26, "STAR STYLE  ·  " + AstraVisualsClient.ORBIT_STAR_STYLES[c.orbitStarStyleIndex], false, false);
        ctx.fill(x, y + 148, x + 379, y + 220, surface());
        ctx.fill(x, y + 148, x + 3, y + 220, accent());
        drawText(ctx, "LIVE TARGET OVERLAY", x + 12, y + 159, accent(), true);
        drawText(ctx, "3D starbursts orbit the target's real hitbox at varied heights.", x + 12, y + 177, 0xFFFFFFFF, false);
        drawText(ctx, "Choose Ice, Gold, Purple or animated Rainbow sparkles.", x + 12, y + 193, textMuted(), false);
        drawText(ctx, "Client-side only — visible to you, not other players.", x + 12, y + 207, 0xFFFFC56B, false);
    }

    private void drawEffectsPage(DrawContext ctx, int x, int y) {
        var c = AstraVisualsClient.config;
        drawToggle(ctx, x, y, 185, 27, "KILL EFFECTS", c.killEffects);
        drawButton(ctx, x + 194, y, 185, 27, "EFFECT  ·  " + AstraVisualsClient.KILL_EFFECTS[c.killEffectIndex], false, false);
        drawToggle(ctx, x, y + 38, 185, 27, "HIT PARTICLES", c.hitParticles);
        drawButton(ctx, x + 194, y + 38, 185, 27, "PARTICLES  ·  " + AstraVisualsClient.HIT_PARTICLE_STYLES[c.hitParticleStyleIndex], false, false);
        ctx.fill(x, y + 88, x + 379, y + 177, surface());
        ctx.fill(x, y + 88, x + 3, y + 177, accent());
        drawText(ctx, "AVAILABLE EFFECT PRESETS", x + 12, y + 99, accent(), true);
        drawText(ctx, "Dino Chomp  •  Wing Launch  •  Purple Burst", x + 12, y + 119, 0xFFFFFFFF, false);
        drawText(ctx, "Portal Rift  •  Lightning  •  Pixel Dissolve", x + 12, y + 136, 0xFFFFFFFF, false);
        drawText(ctx, "Cloud Pop  •  Totem Spark  •  Critical / Electric hits", x + 12, y + 153, textMuted(), false);
        drawText(ctx, "Note: effects use particles and stylized UI animation; not full skin-rig animation.", x, y + 192, 0xFFFFC56B, false);
    }

    private void drawThemePage(DrawContext ctx, int x, int y) {
        int[] colors = {0x9B6BFF,0x54D6FF,0xFF70C8,0x69E6A6,0xFFB454,0xF16D6D,0xE7E7F2,0x477DFF};
        String[] names = {"PURPLE", "CYAN", "PINK", "MINT", "AMBER", "CORAL", "ICE", "BLUE"};
        for (int i = 0; i < names.length; i++) {
            int bx = x + (i % 2) * 194;
            int by = y + (i / 2) * 34;
            int color = colors[i];
            drawSwatch(ctx, bx, by, 185, 28, names[i], color, AstraVisualsClient.config.accentColor == color);
        }
        int controlsY = y + 151;
        drawButton(ctx, x, controlsY, 185, 27, "PANEL OPACITY  −", false, false);
        drawButton(ctx, x + 194, controlsY, 185, 27, "PANEL OPACITY  +", false, false);
        drawText(ctx, "Current opacity: " + AstraVisualsClient.config.opacity + "%", x, controlsY + 39, textMuted(), false);
        drawText(ctx, "Accent color is applied to tabs, borders, toggles, highlights and HUD.", x, controlsY + 55, textMuted(), false);
    }

    private void drawFontsPage(DrawContext ctx, int x, int y) {
        var c = AstraVisualsClient.config;
        for (int i = 0; i < AstraVisualsClient.FONT_NAMES.length; i++) {
            int bx = x + (i % 2) * 194;
            int by = y + (i / 2) * 39;
            boolean selected = c.fontIndex == i;
            drawButton(ctx, bx, by, 185, 32, AstraVisualsClient.FONT_NAMES[i], selected, selected);
        }
        drawText(ctx, "Selected font: " + AstraVisualsClient.FONT_NAMES[c.fontIndex], x, y + 205, accent(), true);
        drawText(ctx, "Fonts are bundled locally; no download is needed in-game.", x, y + 222, textMuted(), false);
    }

    private void drawCustomPage(DrawContext ctx, int x, int y) {
        var c = AstraVisualsClient.config;
        drawText(ctx, "ENCHANTED ITEM GLINT", x, y, accent(), true);
        drawToggle(ctx, x, y + 18, 185, 26, "CUSTOM GLINT", c.customGlintEnabled);
        drawButton(ctx, x + 194, y + 18, 185, 26,
                "STYLE · " + AstraVisualsClient.GLINT_STYLES[c.glintStyleIndex], true, true);
        int[] preview = AstraVisualsClient.GLINT_PALETTES[c.glintStyleIndex];
        for (int i = 0; i < preview.length; i++) {
            int sw = Math.max(1, 150 / preview.length);
            ctx.fill(x + 12 + i * sw, y + 51, x + 12 + (i + 1) * sw - 2, y + 59,
                    0xFF000000 | (preview[i] & 0xFFFFFF));
        }
        drawText(ctx, "Aqua / Gold / Purple / Rainbow / Blue / Black / Emerald / Ruby", x, y + 65, textMuted(), false);
        ctx.fill(x, y + 84, x + 379, y + 85, 0x443F3450);
        drawText(ctx, "FONT LIBRARY · 10 TYPEFACES", x, y + 94, accent(), true);
        drawText(ctx, "Preview: The quick brown fox 012345", x, y + 111, 0xFFFFFFFF, false);
        for (int i = 0; i < AstraVisualsClient.FONT_NAMES.length; i++) {
            int bx = x + (i % 2) * 194;
            int by = y + 130 + (i / 2) * 20;
            boolean selected = c.fontIndex == i;
            drawButton(ctx, bx, by, 185, 18, AstraVisualsClient.FONT_NAMES[i], selected, selected);
        }
        drawText(ctx, "CUSTOM SKYBOX TEXTURES · 5 PANORAMAS", x, y + 238, accent(), true);
        drawToggle(ctx, x, y + 255, 185, 23, "CUSTOM SKYBOX", c.skyEffectsEnabled);
        drawText(ctx, "Choose a panorama preset", x + 194, y + 261, textMuted(), false);
        for (int i = 0; i < AstraVisualsClient.SKY_STYLES.length; i++) {
            int bx = x + (i % 3) * 129;
            int by = y + 286 + (i / 3) * 24;
            boolean selected = c.skyStyleIndex == i;
            drawButton(ctx, bx, by, 120, 21, AstraVisualsClient.SKY_STYLES[i], selected, selected);
        }
        drawText(ctx, "Font and glint settings are applied to ASTRA HUD rendering.", x, y + 338, textMuted(), false);
    }

    private void clickCustom(double mx, double my, int x, int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx, my, x, y + 18, 185, 26)) c.customGlintEnabled = !c.customGlintEnabled;
        else if (inside(mx, my, x + 194, y + 18, 185, 26))
            c.glintStyleIndex = (c.glintStyleIndex + 1) % AstraVisualsClient.GLINT_STYLES.length;
        else if (inside(mx, my, x, y + 255, 185, 23)) c.skyEffectsEnabled = !c.skyEffectsEnabled;
        else {
            boolean handled = false;
            for (int i = 0; i < AstraVisualsClient.FONT_NAMES.length; i++) {
                int bx = x + (i % 2) * 194, by = y + 130 + (i / 2) * 20;
                if (inside(mx, my, bx, by, 185, 18)) {
                    c.fontIndex = i;
                    status = "Font changed to " + AstraVisualsClient.FONT_NAMES[i];
                    handled = true;
                    break;
                }
            }
            if (!handled) for (int i = 0; i < AstraVisualsClient.SKY_STYLES.length; i++) {
                int bx = x + (i % 3) * 129, by = y + 286 + (i / 3) * 24;
                if (inside(mx, my, bx, by, 120, 21)) {
                    c.skyStyleIndex = i;
                    status = "Sky preset: " + AstraVisualsClient.SKY_STYLES[i];
                    break;
                }
            }
        }
        save();
    }

    private void drawModuleSettings(DrawContext ctx, int x, int y) {
        var c = AstraVisualsClient.config;
        boolean enabled = c.enabled.getOrDefault(selectedModule, true);
        drawButton(ctx, x, y, 185, 30, "BACK TO HUD MODULES", false, true);
        drawToggle(ctx, x, y + 48, 185, 30, "MODULE ENABLED", enabled);
        drawText(ctx, "HUD POSITION", x, y + 101, accent(), true);
        drawText(ctx, "X: " + c.x.getOrDefault(selectedModule, 10), x, y + 122, 0xFFFFFFFF, false);
        drawText(ctx, "Y: " + c.y.getOrDefault(selectedModule, 10), x + 110, y + 122, 0xFFFFFFFF, false);
        drawButton(ctx, x, y + 145, 185, 28, "RESET POSITION", false, false);
        ctx.fill(x, y + 190, x + 379, y + 260, surface());
        ctx.fill(x, y + 190, x + 3, y + 260, accent());
        drawText(ctx, selectedModule, x + 13, y + 202, accent(), true);
        drawText(ctx, "Use the HUD editor to drag this widget to a new location.", x + 13, y + 223, 0xFFFFFFFF, false);
        drawText(ctx, "Changes are saved automatically.", x + 13, y + 242, textMuted(), false);
    }

    private void drawPerformancePage(DrawContext ctx, int x, int y) {
        var c = AstraVisualsClient.config;
        drawToggle(ctx, x, y, 185, 29, "ASTRA PARTICLES OFF", c.disableAstraParticles);
        drawToggle(ctx, x + 194, y, 185, 29, "REDUCED ANIMATIONS", c.reducedAnimations);
        drawToggle(ctx, x, y + 39, 185, 29, "HIDE TARGET OUTLINE", c.hideTargetOutline);
        drawToggle(ctx, x + 194, y + 39, 185, 29, "HIDE KILL OVERLAY", c.hideKillOverlay);
        drawToggle(ctx, x, y + 78, 185, 29, "LOW DETAIL HUD", c.lowDetailHud);
        drawToggle(ctx, x + 194, y + 78, 185, 29, "HIDE ALL PARTICLES", c.hideVanillaParticles);
        drawToggle(ctx, x, y + 117, 185, 29, "NO ENCHANT GLINT", c.hideEnchantmentGlint);
        ctx.fill(x, y + 164, x + 379, y + 255, surface());
        ctx.fill(x, y + 164, x + 3, y + 255, accent());
        drawText(ctx, "REAL PERFORMANCE OPTIONS", x + 12, y + 176, accent(), true);
        drawText(ctx, "Particle and enchantment switches affect Minecraft", x + 12, y + 197, 0xFFFFFFFF, false);
        drawText(ctx, "rendering through client mixins. ASTRA options", x + 12, y + 214, 0xFFFFFFFF, false);
        drawText(ctx, "reduce this mod's own rendering workload.", x + 12, y + 231, textMuted(), false);
        drawText(ctx, "Fog removal is not included yet.", x, y + 270, 0xFFFFC56B, false);
    }

    private void clickPerformance(double mx, double my, int x, int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx, my, x, y, 185, 29)) c.disableAstraParticles = !c.disableAstraParticles;
        else if (inside(mx, my, x + 194, y, 185, 29)) c.reducedAnimations = !c.reducedAnimations;
        else if (inside(mx, my, x, y + 39, 185, 29)) c.hideTargetOutline = !c.hideTargetOutline;
        else if (inside(mx, my, x + 194, y + 39, 185, 29)) c.hideKillOverlay = !c.hideKillOverlay;
        else if (inside(mx, my, x, y + 78, 185, 29)) c.lowDetailHud = !c.lowDetailHud;
        else if (inside(mx, my, x + 194, y + 78, 185, 29)) c.hideVanillaParticles = !c.hideVanillaParticles;
        else if (inside(mx, my, x, y + 117, 185, 29)) c.hideEnchantmentGlint = !c.hideEnchantmentGlint;
        save();
    }

    private void drawProfilePage(DrawContext ctx, int x, int y) {
        ctx.fill(x, y, x + 379, y + 75, surface());
        ctx.fill(x, y, x + 3, y + 75, accent());
        drawText(ctx, "SHARE YOUR SETUP", x + 12, y + 12, accent(), true);
        drawText(ctx, "Copies a compact code with toggles, positions and theme.", x + 12, y + 31, 0xFFFFFFFF, false);
        drawText(ctx, "Send the code to a friend to import the same layout.", x + 12, y + 48, textMuted(), false);
        if (profileField != null) profileField.setX(x);
        drawButton(ctx, x, y + 120, 185, 28, "COPY PROFILE CODE", false, true);
        drawButton(ctx, x + 194, y + 120, 185, 28, "IMPORT PROFILE", false, false);
    }

    private void drawToggle(DrawContext ctx, int x, int y, int w, int h, String label, boolean on) {
        drawButton(ctx, x, y, w, h, label, on, on);
        int dot = on ? accent() : 0xFF6D6478;
        ctx.fill(x + w - 20, y + 8, x + w - 9, y + 19, dot);
    }

    private void drawButton(DrawContext ctx, int x, int y, int w, int h, String label, boolean active, boolean strong) {
        int base = active ? accentSoft() : surface();
        ctx.fill(x, y, x + w, y + h, base);
        ctx.fill(x, y, x + 2, y + h, active || strong ? accent() : 0x665D526C);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, active ? accent() : 0x334D425C);
        drawCentered(ctx, label, x + w / 2, y + (h - 8) / 2, 0xFFF5F1FC);
    }

    private void drawSwatch(DrawContext ctx, int x, int y, int w, int h, String name, int color, boolean selected) {
        ctx.fill(x, y, x + w, y + h, selected ? accentSoft() : surface());
        ctx.fill(x + 8, y + 7, x + 23, y + 22, 0xFF000000 | color);
        drawText(ctx, name, x + 32, y + 10, 0xFFF5F1FC, selected);
        if (selected) drawText(ctx, "✓", x + w - 18, y + 9, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = panelX, y = panelY;
        if (selectedModule != null) {
            if (click.button() == 0) {
                int cx = x + 136, cy = y + 83;
                if (inside(mx, my, cx, cy, 185, 30)) {
                    selectedModule = null;
                    clearAndInit();
                    return true;
                }
                if (inside(mx, my, cx, cy + 48, 185, 30)) {
                    AstraVisualsClient.config.enabled.put(selectedModule,
                            !AstraVisualsClient.config.enabled.getOrDefault(selectedModule, true));
                    save();
                    return true;
                }
                if (inside(mx, my, cx, cy + 145, 185, 28)) {
                    AstraVisualsClient.config.x.put(selectedModule, 10);
                    AstraVisualsClient.config.y.put(selectedModule, 10);
                    save();
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }
        if (click.button() == 1 && page == Page.HUD) {
            int cx = x + 136, cy = y + 83;
            String[] modules = AstraVisualsClient.MODULES;
            for (int i = 0; i < modules.length; i++) {
                int bx = cx + (i % 3) * 129, by = cy + (i / 3) * 31;
                if (inside(mx, my, bx, by, 120, 25)) {
                    selectedModule = modules[i];
                    clearAndInit();
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        if (mx >= x + 10 && mx <= x + 106) {
            for (int i = 0; i < Page.values().length; i++) {
                int by = y + 64 + i * 39;
                if (inside(mx, my, x + 10, by, 96, 36)) {
                    page = Page.values()[i];
                    selectedModule = null;
                    clearAndInit();
                    return true;
                }
            }
        }
        int cx = x + 136, cy = y + 83;
        switch (page) {
            case HUD -> clickHud(mx, my, cx, cy);
            case TARGET -> clickTarget(mx, my, cx, cy);
            case EFFECTS -> clickEffects(mx, my, cx, cy);
            case PERFORMANCE -> clickPerformance(mx, my, cx, cy);
            case THEME -> clickTheme(mx, my, cx, cy);
            case STYLE -> clickCustom(mx, my, cx, cy);
            case PROFILES -> clickProfiles(mx, my, cx, cy);
        }
        return super.mouseClicked(click, doubled);
    }

    private void clickHud(double mx, double my, int x, int y) {
        String[] modules = AstraVisualsClient.MODULES;
        for (int i = 0; i < modules.length; i++) {
            int bx = x + (i % 3) * 129, by = y + (i / 3) * 31;
            if (inside(mx, my, bx, by, 120, 25)) {
                String module = modules[i];
                AstraVisualsClient.config.enabled.put(module, !AstraVisualsClient.config.enabled.getOrDefault(module, true));
                save(); return;
            }
        }
        int actionsY = y + ((modules.length + 2) / 3) * 31 + 8;
        if (inside(mx, my, x, actionsY, 185, 27)) {
            AstraVisualsClient.config.hudEnabled = !AstraVisualsClient.config.hudEnabled; save();
        } else if (inside(mx, my, x + 194, actionsY, 185, 27)) {
            client.setScreen(new HudEditorScreen());
        }
    }

    private void clickTarget(double mx, double my, int x, int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx,my,x,y,185,27)) c.targetVisuals = !c.targetVisuals;
        else if (inside(mx,my,x+194,y,185,27)) c.targetStyleIndex = (c.targetStyleIndex+1)%AstraVisualsClient.TARGET_STYLES.length;
        else if (inside(mx,my,x,y+38,185,27)) c.targetSize = c.targetSize >= 64 ? 16 : c.targetSize+8;
        else if (inside(mx,my,x+194,y+38,185,27)) c.targetOpacity = c.targetOpacity >= 100 ? 30 : c.targetOpacity+10;
        else if (inside(mx,my,x,y+76,185,27)) c.targetSpeed = c.targetSpeed >= 10 ? 1 : c.targetSpeed+1;
        else if (inside(mx,my,x,y+112,185,26)) c.orbitStarsEnabled = !c.orbitStarsEnabled;
        else if (inside(mx,my,x+194,y+112,185,26)) c.orbitStarStyleIndex = (c.orbitStarStyleIndex+1)%AstraVisualsClient.ORBIT_STAR_STYLES.length;
        save();
    }

    private void clickEffects(double mx, double my, int x, int y) {
        var c = AstraVisualsClient.config;
        if (inside(mx,my,x,y,185,27)) c.killEffects = !c.killEffects;
        else if (inside(mx,my,x+194,y,185,27)) c.killEffectIndex = (c.killEffectIndex+1)%AstraVisualsClient.KILL_EFFECTS.length;
        else if (inside(mx,my,x,y+38,185,27)) c.hitParticles = !c.hitParticles;
        else if (inside(mx,my,x+194,y+38,185,27)) c.hitParticleStyleIndex = (c.hitParticleStyleIndex+1)%AstraVisualsClient.HIT_PARTICLE_STYLES.length;
        save();
    }

    private void clickTheme(double mx, double my, int x, int y) {
        int[] colors = {0x9B6BFF,0x54D6FF,0xFF70C8,0x69E6A6,0xFFB454,0xF16D6D,0xE7E7F2,0x477DFF};
        for (int i = 0; i < colors.length; i++) {
            int bx = x + (i % 2) * 194, by = y + (i / 2) * 34;
            if (inside(mx,my,bx,by,185,28)) { AstraVisualsClient.config.accentColor = colors[i]; save(); return; }
        }
        int controlsY = y + 151;
        if (inside(mx,my,x,controlsY,185,27)) AstraVisualsClient.config.opacity = Math.max(20,AstraVisualsClient.config.opacity-10);
        else if (inside(mx,my,x+194,controlsY,185,27)) AstraVisualsClient.config.opacity = Math.min(100,AstraVisualsClient.config.opacity+10);
        save();
    }

    private void clickFonts(double mx, double my, int x, int y) {
        for (int i = 0; i < AstraVisualsClient.FONT_NAMES.length; i++) {
            int bx = x + (i % 2) * 194, by = y + (i / 2) * 39;
            if (inside(mx, my, bx, by, 185, 32)) {
                AstraVisualsClient.config.fontIndex = i;
                status = "Font changed to " + AstraVisualsClient.FONT_NAMES[i];
                save();
                return;
            }
        }
    }

    private void clickProfiles(double mx, double my, int x, int y) {
        if (inside(mx,my,x,y+120,185,28)) {
            client.keyboard.setClipboard(AstraVisualsClient.exportProfile());
            status = "Profile code copied to clipboard";
        } else if (inside(mx,my,x+194,y+120,185,28)) {
            boolean ok = profileField != null && AstraVisualsClient.importProfile(profileField.getText());
            status = ok ? "Profile imported successfully" : "Invalid ASTRA1 profile code";
        }
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private void save() { AstraVisualsClient.saveConfig(); }
    @Override public boolean charTyped(CharInput input) { return super.charTyped(input); }
    @Override public boolean keyPressed(KeyInput input) {
        if (input.isEscape()) { close(); return true; }
        return super.keyPressed(input);
    }
    @Override public void close() { AstraVisualsClient.saveConfig(); super.close(); }
    @Override public boolean shouldPause() { return false; }
}
