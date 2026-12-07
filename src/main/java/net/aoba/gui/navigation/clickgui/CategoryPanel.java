/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aoba.event.events.MouseClickEvent;
import net.aoba.event.events.MouseMoveEvent;
import net.aoba.gui.UIElement;
import net.aoba.gui.colors.Color;
import net.aoba.gui.components.ModuleComponent;
import net.aoba.gui.components.ScrollComponent;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.ResizeMode;
import net.aoba.gui.types.Thickness;
import net.aoba.module.Module;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

/** Independent, draggable category panel backed by actual registered modules. */
public final class CategoryPanel extends Window {
    private static final Shader BACK = Shader.solid(new Color(18, 18, 20, 225));
    private static final Shader BORDER = Shader.solid(new Color(70, 70, 70, 220));
    private static final Shader HEADER = Shader.solid(new Color(27, 27, 29, 240));
    private static final Shader ORANGE = Shader.solid(new Color(255, 106, 0));
    private final Map<Module, ModuleComponent> rows = new LinkedHashMap<>();
    private final ScrollComponent scroll = new ScrollComponent();

    public CategoryPanel(String title, List<Module> modules, ClassicLayout.Bounds bounds) {
        super("classic_category_" + title, bounds.x(), bounds.y(), bounds.width(), bounds.height());
        resizeMode = ResizeMode.None;
        setProperty(UIElement.MinWidthProperty, 100f); setProperty(UIElement.MinHeightProperty, 60f);
        setProperty(UIElement.PaddingProperty, new Thickness(4f));
        unbindProperty(UIElement.BackgroundProperty); unbindProperty(UIElement.BorderProperty);
        unbindProperty(UIElement.CornerRadiusProperty); unbindProperty(UIElement.BorderThicknessProperty);
        setProperty(UIElement.BackgroundProperty, BACK); setProperty(UIElement.BorderProperty, BORDER);
        setProperty(UIElement.CornerRadiusProperty, 0f); setProperty(UIElement.BorderThicknessProperty, 1f);

        StackPanelComponent root = new StackPanelComponent(); root.setSpacing(3f); root.setLastChildFill(true);
        StringComponent header = new StringComponent("◆  " + title.toUpperCase(java.util.Locale.ROOT));
        header.setProperty(StringComponent.FontSizeProperty, 11f);
        header.setProperty(UIElement.ForegroundProperty, ORANGE);
        header.setProperty(UIElement.HeightProperty, 20f);
        header.setProperty(UIElement.IsHitTestVisibleProperty, false);
        root.addChild(header);
        StackPanelComponent list = new StackPanelComponent(); list.setSpacing(0f);
        modules.stream().filter(m -> m.getCategory().getName().equalsIgnoreCase(title))
                .sorted(java.util.Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER)).forEach(module -> {
            ModuleComponent row = new ModuleComponent(); row.setProperty(ModuleComponent.ModuleProperty, module);
            rows.put(module, row); list.addChild(row);
        });
        scroll.setContent(list); root.addChild(scroll); setContent(root);
    }
    public void filter(String query) {
        for (var row : rows.entrySet())
            row.getValue().setProperty(UIElement.IsVisibleProperty,
                    BrowserLayout.matches(row.getKey().getName(), row.getKey().getCategory().getName(), null, query));
        scroll.setProperty(ScrollComponent.ScrollOffsetProperty, 0f);
        invalidateMeasure();
    }
    public void restoreSettingsWindows() { rows.values().forEach(ModuleComponent::restoreSettingsWindow); }
    public void clampToScreen(int width, int height) {
        var b = ClassicLayout.clamp(position.getX(), position.getY(), position.getWidth(), position.getHeight(), width, height);
        position.setX(b.x()); position.setY(b.y());
    }
    @Override public void draw(Renderer2D renderer, float partialTicks) {
        if (!getProperty(UIElement.IsVisibleProperty)) return;
        var b = getActualSize();
        super.draw(renderer, partialTicks);
        renderer.drawBox(b.x() + 1, b.y() + 24, b.width() - 2, 1, ORANGE);
    }
    @Override public void onMouseClick(MouseClickEvent event) {
        if (!getProperty(UIElement.IsVisibleProperty)) return;
        var b = getActualSize();
        if (event.action == MouseAction.DOWN && b.intersects((float)event.mouseX, (float)event.mouseY)
                && event.mouseY > b.y() + 25) {
            if (getContent() != null) getContent().onMouseClick(event);
            if (!event.isCancelled()) { parentPage.moveToFront(this); event.cancel(); }
            return;
        }
        super.onMouseClick(event);
    }
    @Override public void onMouseMove(MouseMoveEvent event) {
        super.onMouseMove(event);
        if (isMoving) clampToScreen(MC.getWindow().getScreenWidth(), MC.getWindow().getScreenHeight());
    }
}
