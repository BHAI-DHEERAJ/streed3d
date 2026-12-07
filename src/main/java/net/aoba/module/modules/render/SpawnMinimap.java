/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.Locale;
import net.aoba.Aoba;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.gui.GuiManager;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.render.spawnmap.SpawnMapMath;
import net.aoba.module.modules.render.spawnmap.SpawnMapMath.Point;
import net.aoba.module.modules.render.spawnmap.SpawnMapMath.Projection;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.client.gui.Font;

/** A north-up coordinate radar. It never reads or renders terrain or entities. */
public final class SpawnMinimap extends Module implements Render2DListener {
    private final FloatSetting size = number("size", "Map size", "Square size in GUI pixels.", 120, 72, 220, 4);
    private final FloatSetting horizontal = number("x", "Horizontal position", "Percent across the available screen width; 100 is right.", 100, 0, 100, 1);
    private final FloatSetting vertical = number("y", "Vertical position", "Percent down the available screen height; 0 is top.", 0, 0, 100, 1);
    private final FloatSetting zoom = number("zoom", "Minimum half-span", "Minimum map half-width in blocks; grows automatically to keep origin and player visible.", 64, 16, 4096, 16);
    private final FloatSetting opacity = number("opacity", "Background opacity", "Background opacity, in percent.", 75, 0, 100, 5);
    private final BooleanSetting coordinates = flag("coordinates", "Coordinates", true);
    private final BooleanSetting distance = flag("distance", "Distance and bearing", true);
    private final BooleanSetting compass = flag("compass", "Compass directions", true);
    private Shader background;
    private float previousOpacity = -1;
    private static final Shader BORDER = Shader.solid(new Color(91, 119, 142, 190));
    private static final Shader GRID = Shader.solid(new Color(140, 164, 184, 45));
    private static final Shader AXIS = Shader.solid(new Color(140, 164, 184, 115));
    private static final Shader SPAWN = Shader.solid(new Color(255, 194, 88, 255));
    private static final Shader PLAYER = Shader.solid(new Color(86, 239, 255, 255));
    private static final Shader TEXT = Shader.solid(new Color(228, 238, 246, 255));
    private static final Shader MUTED = Shader.solid(new Color(157, 178, 193, 255));

    private static FloatSetting number(String id, String name, String description, float initial, float min, float max, float step) {
        return FloatSetting.builder().id("spawnmap_" + id).displayName(name).description(description)
                .defaultValue(initial).minValue(min).maxValue(max).step(step).build();
    }
    private static BooleanSetting flag(String id, String name, boolean initial) {
        return BooleanSetting.builder().id("spawnmap_" + id).displayName(name).description("Show " + name.toLowerCase(Locale.ROOT) + ".").defaultValue(initial).build();
    }
    public SpawnMinimap() {
        super("SpawnMinimap"); setCategory(Category.of("Render"));
        setDescription("Coordinate-only radar centered between you and X=0 Z=0.");
        addSettings(size, horizontal, vertical, zoom, opacity, coordinates, distance, compass);
    }
    @Override public void onEnable() { Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this); }
    @Override public void onDisable() { Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this); }
    @Override public void onToggle() { }

    @Override public void onRender(Render2DEvent event) {
        if (MC.player == null || MC.level == null || MC.options.hideGui) return;
        Renderer2D r = event.getRenderer();
        Font font = GuiManager.fontSetting.getValue().getRenderer();
        float screenW = (float) MC.getWindow().getWidth() / MC.getWindow().getGuiScale();
        float screenH = (float) MC.getWindow().getHeight() / MC.getWindow().getGuiScale();
        int lines = (coordinates.getValue() ? 1 : 0) + (distance.getValue() ? 2 : 0);
        float infoHeight = lines == 0 ? 0 : 6 + 10 * lines;
        float mapSize = Math.max(1, Math.min(size.getValue(), Math.min(screenW - 8, screenH - infoHeight - 8)));
        float totalHeight = mapSize + infoHeight;
        float x = 4 + Math.max(0, screenW - mapSize - 8) * horizontal.getValue() / 100f;
        float y = 4 + Math.max(0, screenH - totalHeight - 8) * vertical.getValue() / 100f;
        if (background == null || previousOpacity != opacity.getValue()) {
            previousOpacity = opacity.getValue();
            background = Shader.solid(new Color(12, 20, 29, Math.round(previousOpacity * 2.55f)));
        }
        r.drawRoundedBox(x, y, mapSize, totalHeight, 4, background);
        r.drawBoxOutline(x, y, mapSize, totalHeight, 1f, BORDER);

        double px = MC.player.getX(), pz = MC.player.getZ();
        Projection projection = SpawnMapMath.projection(px, pz, zoom.getValue());
        // Leave room for arrow tips and compass labels at the edges.
        float pad = 12, left = x + pad, top = y + pad, plot = Math.max(1, mapSize - pad * 2);
        drawGrid(r, projection, left, top, plot);
        Point origin = projection.project(0, 0);
        Point player = projection.project(px, pz);
        float sx = left + (float) origin.x() * plot, sy = top + (float) origin.y() * plot;
        float mx = left + (float) player.x() * plot, my = top + (float) player.y() * plot;
        r.drawEllipse(sx, sy, 3, SPAWN);
        label(r, font, "SPAWN", Math.min(x + mapSize - 35, sx + 4), Math.max(y + 3, sy - 8), MUTED, 0.55f, 34);
        Point heading = SpawnMapMath.heading(MC.player.getYRot());
        float dx = (float) heading.x(), dy = (float) heading.y();
        float[] arrow = { 0.5f + 0.5f * dx, 0.5f + 0.5f * dy,
                0.5f - 0.32f * dx - 0.34f * dy, 0.5f - 0.32f * dy + 0.34f * dx,
                0.5f - 0.32f * dx + 0.34f * dy, 0.5f - 0.32f * dy - 0.34f * dx };
        r.drawPolygon(mx - 5, my - 5, 10, 10, arrow, PLAYER);
        if (compass.getValue()) {
            label(r, font, "N", x + mapSize / 2 - 2, y + 2, TEXT, 0.7f, 10);
            label(r, font, "S", x + mapSize / 2 - 2, y + mapSize - 9, TEXT, 0.7f, 10);
            label(r, font, "W", x + 3, y + mapSize / 2 - 4, TEXT, 0.7f, 10);
            label(r, font, "E", x + mapSize - 9, y + mapSize / 2 - 4, TEXT, 0.7f, 10);
        }
        float textY = y + mapSize + 3;
        if (coordinates.getValue()) {
            String text = String.format(Locale.ROOT, "X %.1f  Y %.1f  Z %.1f", px, MC.player.getY(), pz);
            label(r, font, text, x + 5, textY, TEXT, 0.75f, mapSize - 10); textY += 10;
        }
        if (distance.getValue()) {
            String text = String.format(Locale.ROOT, "Origin: %.1f blocks", SpawnMapMath.distance(px, pz));
            label(r, font, text, x + 5, textY, TEXT, 0.75f, mapSize - 10); textY += 10;
            String bearing = SpawnMapMath.relativeDirection(px, pz);
            label(r, font, "Position: " + bearing + (bearing.equals("at origin") ? "" : " of origin"), x + 5, textY, MUTED, 0.75f, mapSize - 10);
        }
    }
    private static void label(Renderer2D r, Font font, String text, float x, float y, Shader shader, float scale, float maxWidth) {
        float actual = Math.min(scale, maxWidth / Math.max(1, font.width(text)));
        r.drawStringWithScale(text, x, y, shader, actual, font);
    }
    private static void drawGrid(Renderer2D r, Projection p, float left, float top, float size) {
        double step = SpawnMapMath.gridStep(p.halfSpan());
        double minX = p.centerX() - p.halfSpan(), minZ = p.centerZ() - p.halfSpan();
        for (double gx = Math.ceil(minX / step) * step; gx <= p.centerX() + p.halfSpan(); gx += step) {
            float x = left + (float) p.project(gx, 0).x() * size;
            r.drawLine(x, top, x, top + size, Math.abs(gx) < step * 0.0001 ? AXIS : GRID);
        }
        for (double gz = Math.ceil(minZ / step) * step; gz <= p.centerZ() + p.halfSpan(); gz += step) {
            float y = top + (float) p.project(0, gz).y() * size;
            r.drawLine(left, y, left + size, y, Math.abs(gz) < step * 0.0001 ? AXIS : GRID);
        }
    }
}
