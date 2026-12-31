package com.astravisuals;

import java.util.LinkedHashMap;
import java.util.Map;

public final class AstraConfig {
    public boolean hudEnabled = true;
    public boolean targetVisuals = true;
    public boolean killEffects = true;
    public int accentColor = 0x9B6BFF;
    public int opacity = 82;
    public int targetStyleIndex = 0;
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
