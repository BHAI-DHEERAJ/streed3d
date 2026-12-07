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
        float width = Math.max(100, Math.min(170, (screenWidth - 50) / 4));
        float height = Math.max(100, Math.min(300, screenHeight * 0.54f));
        float x = index == 4 ? 10 + 2 * (width + 8) : 10 + index * (width + 8);
        float y = index == 4 ? 105 + height : 90;
        return clamp(x, y, width, height, screenWidth, screenHeight);
    }
}
