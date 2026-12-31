package com.astravisuals;

import java.util.LinkedHashMap;
import java.util.Map;

public final class AstraConfig {
    public boolean hudEnabled = true;
    public boolean targetVisuals = true;
    public boolean killEffects = true;
    public boolean hitParticles = true;
    public int hitParticleStyleIndex = 0;
    public int accentColor = 0x9B6BFF;
    public int opacity = 82;
    public int targetStyleIndex = 0;
    public int fontIndex = 0;
    public boolean skyEffectsEnabled = true;
    public boolean orbitStarsEnabled = true;
    public int orbitStarStyleIndex = 0;
    public int skyStyleIndex = 0;
    public boolean customGlintEnabled = true;
    public boolean disableAstraParticles = false;
    public boolean reducedAnimations = false;
    public boolean hideTargetOutline = false;
    public boolean hideKillOverlay = false;
    public boolean lowDetailHud = false;
    public boolean hideVanillaParticles = false;
    public boolean hideEnchantmentGlint = false;
    public int glintStyleIndex = 0;
    public int hitboxColorIndex = 0;
    public int targetSize = 24;
    public int targetOpacity = 90;
    public int targetSpeed = 5;
    public int killEffectIndex = 0;
    public Map<String, Boolean> enabled = new LinkedHashMap<>();
    public Map<String, Integer> x = new LinkedHashMap<>();
    public Map<String, Integer> y = new LinkedHashMap<>();

    public void ensureDefaults() {
        if (enabled == null) enabled = new LinkedHashMap<>();
        if (x == null) x = new LinkedHashMap<>();
        if (y == null) y = new LinkedHashMap<>();
        targetStyleIndex = Math.max(0, Math.min(targetStyleIndex, AstraVisualsClient.TARGET_STYLES.length - 1));
        fontIndex = Math.max(0, Math.min(fontIndex, AstraVisualsClient.FONT_IDS.length - 1));
        skyStyleIndex = Math.max(0, Math.min(skyStyleIndex, AstraVisualsClient.SKY_STYLES.length - 1));
        orbitStarStyleIndex = Math.max(0, Math.min(orbitStarStyleIndex, AstraVisualsClient.ORBIT_STAR_STYLES.length - 1));
        glintStyleIndex = Math.max(0, Math.min(glintStyleIndex, AstraVisualsClient.GLINT_STYLES.length - 1));
        hitboxColorIndex = Math.max(0, Math.min(hitboxColorIndex, AstraVisualsClient.HITBOX_COLORS.length - 1));
        killEffectIndex = Math.max(0, Math.min(killEffectIndex, AstraVisualsClient.KILL_EFFECTS.length - 1));
        hitParticleStyleIndex = Math.max(0, Math.min(hitParticleStyleIndex, AstraVisualsClient.HIT_PARTICLE_STYLES.length - 1));
        targetSize = Math.max(8, Math.min(targetSize, 80));
        targetOpacity = Math.max(20, Math.min(targetOpacity, 100));
        targetSpeed = Math.max(1, Math.min(targetSpeed, 10));
        String[] names = AstraVisualsClient.MODULES;
        int yy = 10;
        for (String name : names) {
            enabled.putIfAbsent(name, true);
            x.putIfAbsent(name, 10);
            y.putIfAbsent(name, yy);
            yy += name.equals("Armor HUD") ? 90 : name.equals("Effect Timer") ? 100 : 22;
        }
    }
}
