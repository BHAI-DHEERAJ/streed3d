/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

/** Screen-coordinate layout helpers for the floating ClickGUI. */
public final class ClassicLayout {
    public record Bounds(float x, float y, float width, float height) { }
    private ClassicLayout() { }
    public static Bounds clamp(float x, float y, float width, float height, float screenWidth, float screenHeight) {
        float w = Math.max(1, Math.min(width, screenWidth));
        float h = Math.max(1, Math.min(height, screenHeight));
        return new Bounds(Math.max(0, Math.min(x, screenWidth - w)), Math.max(0, Math.min(y, screenHeight - h)), w, h);
    }
    public static Bounds category(int index, float screenWidth, float screenHeight) {
        float gap = 6f;
        float width = Math.max(72f, Math.min(126f, (screenWidth - 20f - 4f * gap) / 5f));
        float height = Math.max(50f, screenHeight - 36f);
        float x = 10f + index * (width + gap);
        return clamp(x, 8f, width, height, screenWidth, screenHeight);
    }
}
