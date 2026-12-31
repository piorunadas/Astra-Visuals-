package com.astravisuals.gui;

/** Small easing helpers for animated GUI transitions. */
public final class GuiAnimation {
    private GuiAnimation() {}

    public static float easeOutCubic(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        return 1.0f - (float)Math.pow(1.0f - t, 3.0);
    }

    public static float easeInOut(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        return t < 0.5f ? 2.0f * t * t : 1.0f - (float)Math.pow(-2.0f * t + 2.0f, 2.0) / 2.0f;
    }
}
