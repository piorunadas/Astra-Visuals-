package com.astravisuals.config;

import java.util.LinkedHashMap;
import java.util.Map;

/** Runtime settings model. Persist this model using your project's chosen JSON library. */
public final class AstraConfig {
    public int accentColor = 0xFF9B6BFF;
    public boolean cps = true, fps = true, ping = true, armor = true;
    public boolean effects = true, facing = true, coordinates = true, netherCoordinates = true, biome = true;
    public boolean targetVisuals = true, killEffects = true;
    public final Map<String, HudPosition> positions = new LinkedHashMap<>();

    public AstraConfig() {
        positions.put("cps", new HudPosition(8, 70));
        positions.put("fps", new HudPosition(8, 84));
        positions.put("ping", new HudPosition(8, 98));
        positions.put("armor", new HudPosition(8, 115));
        positions.put("effects", new HudPosition(8, 160));
        positions.put("facing", new HudPosition(8, 220));
        positions.put("coordinates", new HudPosition(8, 234));
        positions.put("nether", new HudPosition(8, 248));
        positions.put("biome", new HudPosition(8, 262));
    }

    public static final class HudPosition {
        public int x, y;
        public HudPosition(int x, int y) { this.x = x; this.y = y; }
    }
}
