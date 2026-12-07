package net.aoba.module.modules.render;

import net.minecraft.client.Minecraft;

/** Coordinates both FOV modules so they restore the user's original setting. */
final class FovControl {
    private static boolean fovEnabled, zoomEnabled;
    private static int original;
    private static float target = 90f, factor = 2f;
    private FovControl() { }
    static void setFov(boolean enabled, float value) {
        if (!enabled && !fovEnabled) return;
        beginIfNeeded(enabled);
        fovEnabled = enabled;
        target = value;
        apply();
    }
    static void setZoom(boolean enabled, float value) {
        if (!enabled && !zoomEnabled) return;
        beginIfNeeded(enabled);
        zoomEnabled = enabled;
        factor = value;
        apply();
    }
    private static void beginIfNeeded(boolean enabled) {
        if (enabled && !fovEnabled && !zoomEnabled) original = Minecraft.getInstance().options.fov().get();
    }
    static void apply() {
        int base = fovEnabled ? Math.round(target) : original;
        int result = zoomEnabled ? Math.round(base / factor) : base;
        Minecraft.getInstance().options.fov().set(Math.max(30, Math.min(110, result)));
    }
}
