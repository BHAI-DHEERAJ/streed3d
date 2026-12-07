/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.components;

import net.aoba.event.events.MouseClickEvent;
import net.aoba.gui.GuiManager;
import net.aoba.gui.UIElement;
import net.aoba.gui.colors.Color;
import net.aoba.gui.types.Size;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.EnumSetting;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

/** Compact previous/next selector that reads and updates the existing enum setting. */
public final class EnumCycleComponent extends UIElement {
    private static final Shader ORANGE = Shader.solid(new Color(255, 106, 0));
    private static final Shader WHITE = Shader.solid(new Color(220, 220, 220));
    private final EnumSetting<?> setting;
    public EnumCycleComponent(EnumSetting<?> setting) { this.setting = setting; }
    @Override public Size measure(Size available) { return new Size(available.width(), 36); }
    @Override public void draw(Renderer2D renderer, float partialTicks) {
        if (!getProperty(UIElement.IsVisibleProperty)) return;
        var b = getActualSize(); var font = GuiManager.fontSetting.getValue().getRenderer();
        renderer.drawStringWithScale(setting.displayName, b.x() + 2, b.y() + 1, WHITE, 0.75f, font);
        renderer.drawStringWithScale("<", b.x() + 3, b.y() + 19, ORANGE, 0.9f, font);
        renderer.drawStringWithScale(">", b.x() + b.width() - 12, b.y() + 19, ORANGE, 0.9f, font);
        String value = setting.getValue().name();
        float available = Math.max(1, b.width() - 34);
        float scale = Math.min(0.8f, available / Math.max(1, font.width(value)));
        renderer.drawStringWithScale(value, b.x() + (b.width() - font.width(value) * scale) / 2, b.y() + 19, WHITE, scale, font);
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Override public void onMouseClick(MouseClickEvent event) {
        if (!getProperty(UIElement.IsVisibleProperty) || event.isCancelled() || event.button != MouseButton.LEFT || event.action != MouseAction.DOWN) return;
        var b = getActualSize();
        if (!b.intersects((float)event.mouseX, (float)event.mouseY) || event.mouseY < b.y() + 15) return;
        Enum<?> current = setting.getValue();
        Enum<?>[] values = current.getDeclaringClass().getEnumConstants();
        int direction = event.mouseX < b.x() + b.width() / 2 ? -1 : 1;
        ((EnumSetting) setting).setValue(values[Math.floorMod(current.ordinal() + direction, values.length)]);
        event.cancel();
    }
}
