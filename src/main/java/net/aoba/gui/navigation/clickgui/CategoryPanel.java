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
import net.aoba.module.modules.misc.ClickGui;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

/** Independent, draggable category panel backed by actual registered modules. */
public final class CategoryPanel extends Window {
    private static final Shader BACK = Shader.solid(new Color(25, 25, 25, 245));
    private static final Shader BORDER = Shader.solid(new Color(70, 70, 70, 210));
    private static final Shader HEADER = Shader.solid(new Color(11, 11, 11, 250));
    private static final Shader TITLE = Shader.solid(new Color(225, 225, 225));
    private static final Shader ICON = Shader.solid(new Color(220, 220, 220));
    private final String title;
    private final StringComponent header;
    private ClickGui.Theme appliedTheme;
    private ClickGui.Font appliedFont;
    private float appliedFontSize = -1, appliedWidth = 126f;
    private final Map<Module, ModuleComponent> rows = new LinkedHashMap<>();
    private final ScrollComponent scroll = new ScrollComponent();

    public CategoryPanel(String title, List<Module> modules, ClassicLayout.Bounds bounds) {
        super("column_category_" + title, bounds.x(), bounds.y(), bounds.width(), bounds.height());
        this.title = title;
        resizeMode = ResizeMode.None;
        setProperty(UIElement.MinWidthProperty, 72f); setProperty(UIElement.MinHeightProperty, 60f);
        setProperty(UIElement.PaddingProperty, new Thickness(3f));
        unbindProperty(UIElement.BackgroundProperty); unbindProperty(UIElement.BorderProperty);
        unbindProperty(UIElement.CornerRadiusProperty); unbindProperty(UIElement.BorderThicknessProperty);
        setProperty(UIElement.BackgroundProperty, BACK); setProperty(UIElement.BorderProperty, BORDER);
        setProperty(UIElement.CornerRadiusProperty, 0f); setProperty(UIElement.BorderThicknessProperty, 1f);

        StackPanelComponent root = new StackPanelComponent(); root.setSpacing(0f); root.setLastChildFill(true);
        header = new StringComponent("    " + title);
        header.setProperty(StringComponent.FontSizeProperty, 9f);
        header.setProperty(UIElement.ForegroundProperty, TITLE);
        header.setProperty(UIElement.HeightProperty, 19f);
        header.setProperty(UIElement.IsHitTestVisibleProperty, false);
        root.addChild(header);
        StackPanelComponent list = new StackPanelComponent(); list.setSpacing(0f);
        modules.stream().filter(m -> m.getCategory().getName().equalsIgnoreCase(title))
                .sorted(java.util.Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER)).forEach(module -> {
            ModuleComponent row = new ModuleComponent(); row.setProperty(ModuleComponent.ModuleProperty, module);
            rows.put(module, row); list.addChild(row);
        });
        float naturalHeight = 25f + rows.size() * 19f;
        position.setHeight(Math.min(bounds.height(), Math.max(60f, naturalHeight)));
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
        applyAppearance();
        var b = getActualSize();
        super.draw(renderer, partialTicks);
        // A small monochrome icon in the title strip, matching the reference palette.
        float ix = b.x() + 7, iy = b.y() + 6;
        renderer.drawBoxOutline(ix, iy, 9, 9, 1f, ICON);
        if (title.equals("Combat") || title.equals("Movement"))
            renderer.drawLine(ix + 2, iy + 7, ix + 7, iy + 2, 1f, ICON);
        else if (title.equals("Render")) renderer.drawLine(ix + 4, iy + 1, ix + 4, iy + 8, ICON);
        else renderer.drawBox(ix + 3, iy + 3, 3, 3, ICON);
    }
    private void applyAppearance() {
        if (appliedTheme != ClickGui.theme.getValue()) {
            appliedTheme = ClickGui.theme.getValue();
            Shader background = switch (appliedTheme) {
                case Dark -> BACK;
                case Midnight -> Shader.solid(new Color(19, 27, 42, 245));
                case Purple -> Shader.solid(new Color(40, 25, 48, 245));
            };
            setProperty(UIElement.BackgroundProperty, background);
        }
        if (appliedFont != ClickGui.font.getValue()) {
            appliedFont = ClickGui.font.getValue();
            unbindProperty(UIElement.FontProperty);
            setProperty(UIElement.FontProperty, net.aoba.Aoba.getInstance().fontManager.getFont(appliedFont == ClickGui.Font.Lato ? "lato_regular" : "helvetica"));
        }
        if (appliedFontSize != ClickGui.fontSize.getValue()) {
            appliedFontSize = ClickGui.fontSize.getValue();
            header.setProperty(StringComponent.FontSizeProperty, appliedFontSize);
            rows.values().forEach(row -> row.setLabelFontSize(appliedFontSize));
            invalidateMeasure();
        }
        if (appliedWidth != ClickGui.columnWidth.getValue()) {
            appliedWidth = ClickGui.columnWidth.getValue();
            position.setWidth(Math.min(appliedWidth, MC.getWindow().getScreenWidth()));
            clampToScreen(MC.getWindow().getScreenWidth(), MC.getWindow().getScreenHeight());
        }
    }
    @Override public void onMouseClick(MouseClickEvent event) {
        if (!getProperty(UIElement.IsVisibleProperty)) return;
        var b = getActualSize();
        if (event.action == MouseAction.DOWN && b.intersects((float)event.mouseX, (float)event.mouseY)
                && event.mouseY > b.y() + 22) {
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
