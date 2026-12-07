package net.aoba.gui.navigation.clickgui;

/** Computes default positions without depending on the Minecraft renderer. */
public final class PanelLayout {
    public record Position(float x, float y, float maxListHeight) { }
    private PanelLayout() { }
    public static Position position(int index, int count, int width, int height) {
        int columns = Math.max(1, (Math.max(width, 200) - 20) / 190);
        int rows = Math.max(1, (count + columns - 1) / columns);
        float rowHeight = Math.max(110f, (height - 45f) / rows);
        return new Position(10f + (index % columns) * 190f, 20f + (index / columns) * rowHeight,
                Math.max(50f, rowHeight - 55f));
    }
}
