/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import net.aoba.module.modules.misc.ClickGui;

/** Screen-coordinate layout helpers for the floating ClickGUI. */
public final class ClassicLayout {
    public record Bounds(float x, float y, float width, float height) { }
    private ClassicLayout() { }

    public static Bounds clamp(float x, float y, float width, float height, float screenWidth, float screenHeight) {
        float w = Math.max(1, Math.min(width, screenWidth));
        // Panels may extend below the screen so the whole GUI can scroll, but never so far that
        // one becomes unreachable.
        float h = Math.max(1, height);
        return new Bounds(Math.max(0, Math.min(x, screenWidth - w)),
                Math.max(-4000f, Math.min(y, screenHeight - 30f)), w, h);
    }

    /**
     * Lays the five category cards out left to right. The width honours the user's
     * {@code ClickGui.columnWidth} preference but is capped so all five columns still fit.
     */
    public static Bounds category(int index, float screenWidth, float screenHeight) {
        float gap = 6f;
        float cap = Math.max(72f, (screenWidth - 20f - 4f * gap) / 5f);
        float width = Math.max(72f, Math.min(ClickGui.columnWidth.getValue(), cap));
        float x = 10f + index * (width + gap);
        return new Bounds(x, 8f, width, Math.max(30f, screenHeight - 36f));
    }
}
