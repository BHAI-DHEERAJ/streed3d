/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.Locale;

/** Pure helpers for the ClickGUI's geometry and module filtering. */
public final class BrowserLayout {
    public record Bounds(float x, float y, float width, float height) { }
    private BrowserLayout() { }

    public static Bounds bounds(int screenWidth, int screenHeight) {
        float width = Math.max(180, Math.min(660, screenWidth - 20));
        float height = Math.max(100, Math.min(460, screenHeight - 20));
        return new Bounds(Math.max(0, (screenWidth - width) / 2f),
                Math.max(0, (screenHeight - height) / 2f), width, height);
    }

    public static boolean matches(String moduleName, String category, String selected, String query) {
        boolean categoryMatches = selected == null || selected.equals(category);
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return categoryMatches && moduleName.toLowerCase(Locale.ROOT).contains(needle);
    }
}
