/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aoba.gui.UIElement;
import net.aoba.gui.colors.Color;
import net.aoba.gui.components.PanelComponent;
import net.aoba.gui.components.ModuleComponent;
import net.aoba.gui.components.RectangleComponent;
import net.aoba.gui.components.ScrollComponent;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.components.TextBoxComponent;
import net.aoba.gui.font.FontManager;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.Rectangle;
import net.aoba.gui.types.Size;
import net.aoba.gui.types.ResizeMode;
import net.aoba.gui.types.Thickness;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.utils.input.CursorStyle;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

/** A single, centered module browser with category navigation and search. */
public final class ClickGuiWindow extends Window {
    private static final Shader BACKGROUND = Shader.solid(new Color(19, 21, 29, 250));
    private static final Shader ACCENT = Shader.solid(new Color(100, 124, 244));
    private static final Shader MUTED = Shader.solid(new Color(161, 169, 188));
    private static final Shader SELECTED = Shader.solid(new Color(52, 61, 103));
    private static final Shader CLEAR = Shader.solid(new Color(0, 0, 0, 0));
    private final Map<Module, ModuleComponent> rows = new LinkedHashMap<>();
    private final Map<String, RectangleComponent> categoryButtons = new LinkedHashMap<>();
    private final ScrollComponent scroll = new ScrollComponent();
    private final StringComponent count = new StringComponent();
    private final TextBoxComponent search = new TextBoxComponent();
    private String selectedCategory;

    public ClickGuiWindow(List<Module> modules, int screenWidth, int screenHeight) {
        this(modules, BrowserLayout.bounds(screenWidth, screenHeight));
    }

    private ClickGuiWindow(List<Module> modules, BrowserLayout.Bounds bounds) {
        super("CypherV6Browser", bounds.x(), bounds.y(), bounds.width(), bounds.height());
        moveable = false;
        resizeMode = ResizeMode.None;
        unbindProperty(UIElement.BackgroundProperty);
        unbindProperty(UIElement.BorderProperty);
        unbindProperty(UIElement.CornerRadiusProperty);
        setProperty(UIElement.BackgroundProperty, BACKGROUND);
        setProperty(UIElement.BorderProperty, Shader.solid(new Color(61, 68, 88)));
        setProperty(UIElement.CornerRadiusProperty, 6f);
        setProperty(UIElement.PaddingProperty, new Thickness(16f));

        StackPanelComponent root = new StackPanelComponent();
        root.setSpacing(6f);
        root.setLastChildFill(true);
        StringComponent title = new StringComponent("CYPHER V6");
        title.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        title.setProperty(StringComponent.FontSizeProperty, 18f);
        title.setProperty(UIElement.ForegroundProperty, ACCENT);
        root.addChild(title);
        StringComponent hint = new StringComponent("Left click: toggle   |   Right click or gear: settings   |   Esc: close");
        hint.setProperty(StringComponent.FontSizeProperty, 10f);
        hint.setProperty(UIElement.ForegroundProperty, MUTED);
        root.addChild(hint);

        BrowserColumns columns = new BrowserColumns();
        StackPanelComponent sidebar = new StackPanelComponent();
        sidebar.setSpacing(3f);
        addCategoryButton(sidebar, "All", null);
        modules.stream().map(Module::getCategory).distinct().map(Category::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER).forEach(name -> addCategoryButton(sidebar, name, name));
        columns.addChild(sidebar);

        StackPanelComponent content = new StackPanelComponent();
        content.setSpacing(7f);
        content.setLastChildFill(true);
        search.setProperty(TextBoxComponent.PlaceholderText, "Search modules...");
        search.setProperty(TextBoxComponent.FontSizeProperty, 12f);
        search.setOnTextChanged(text -> updateFilter());
        content.addChild(search);
        count.setProperty(StringComponent.FontSizeProperty, 11f);
        count.setProperty(UIElement.ForegroundProperty, MUTED);
        content.addChild(count);
        StackPanelComponent list = new StackPanelComponent();
        list.setSpacing(3f);
        modules.stream().sorted(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER)).forEach(module -> {
            ModuleComponent row = new ModuleComponent();
            row.setProperty(ModuleComponent.ModuleProperty, module);
            rows.put(module, row);
            list.addChild(row);
        });
        scroll.setContent(list);
        content.addChild(scroll);
        columns.addChild(content);
        root.addChild(columns);
        setContent(root);
        updateFilter();
    }

    private void addCategoryButton(StackPanelComponent sidebar, String title, String category) {
        RectangleComponent button = new RectangleComponent();
        button.unbindProperty(UIElement.CornerRadiusProperty);
        button.setProperty(UIElement.CornerRadiusProperty, 3f);
        button.setProperty(UIElement.PaddingProperty, new Thickness(8f, 5f));
        button.setProperty(UIElement.CursorProperty, CursorStyle.Click);
        StringComponent label = new StringComponent(title);
        label.setProperty(UIElement.IsHitTestVisibleProperty, false);
        button.setContent(label);
        button.setOnClicked(event -> {
            if (event.button == MouseButton.LEFT && event.action == MouseAction.DOWN) {
                selectedCategory = category;
                updateFilter();
                event.cancel();
            }
        });
        categoryButtons.put(title, button);
        sidebar.addChild(button);
    }

    private void updateFilter() {
        int visible = 0;
        String query = search.getProperty(TextBoxComponent.TextProperty);
        for (var entry : rows.entrySet()) {
            Module module = entry.getKey();
            boolean matches = BrowserLayout.matches(module.getName(), module.getCategory().getName(), selectedCategory, query);
            entry.getValue().setProperty(UIElement.IsVisibleProperty, matches);
            if (matches) visible++;
        }
        for (var entry : categoryButtons.entrySet()) {
            boolean active = selectedCategory == null ? entry.getKey().equals("All") : entry.getKey().equals(selectedCategory);
            entry.getValue().setProperty(UIElement.BackgroundProperty, active ? SELECTED : CLEAR);
        }
        count.setProperty(StringComponent.TextProperty, visible + (visible == 1 ? " module" : " modules"));
        scroll.setProperty(ScrollComponent.ScrollOffsetProperty, 0f);
    }

    /** Lays out the sidebar and the scrollable list within the available viewport. */
    private static final class BrowserColumns extends PanelComponent {
        private static final float GAP = 16f;
        private static float sidebarWidth(float width) { return Math.min(125f, Math.max(55f, width * 0.3f)); }
        @Override public Size measure(Size available) {
            float sidebar = sidebarWidth(available.width());
            getChildren().get(0).measureCore(new Size(sidebar, available.height()));
            getChildren().get(1).measureCore(new Size(Math.max(0f, available.width() - sidebar - GAP), available.height()));
            return available;
        }
        @Override public void arrange(Rectangle bounds) {
            setActualSize(bounds);
            float sidebar = sidebarWidth(bounds.width());
            getChildren().get(0).arrange(new Rectangle(bounds.x(), bounds.y(), sidebar, bounds.height()));
            getChildren().get(1).arrange(new Rectangle(bounds.x() + sidebar + GAP, bounds.y(),
                    Math.max(0f, bounds.width() - sidebar - GAP), bounds.height()));
        }
    }

    /** Re-center after resolution changes instead of restoring an off-screen position. */
    public void fitToScreen(int width, int height) {
        BrowserLayout.Bounds bounds = BrowserLayout.bounds(width, height);
        position.setX(bounds.x());
        position.setY(bounds.y());
        position.setWidth(bounds.width());
        position.setHeight(bounds.height());
    }
}
