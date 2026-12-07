/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.aoba.gui.GuiManager;
import net.aoba.gui.UIElement;
import net.aoba.gui.components.ModuleComponent;
import net.aoba.gui.components.ScrollComponent;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.font.FontManager;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.SizeToContent;
import net.aoba.gui.types.Thickness;
import net.aoba.module.Category;
import net.aoba.module.Module;

/** A compact draggable panel with a bounded, scrollable module list. */
public class CategoryPanel extends Window {
    public CategoryPanel(Category category, List<Module> modules, float x, float y, float maxHeight) {
        super("CypherV6_" + category.getName(), x, y, 180f, 50f);
        setSizeToContent(SizeToContent.Height);
        setProperty(UIElement.PaddingProperty, new Thickness(8f));
        StackPanelComponent layout = new StackPanelComponent();
        layout.setSpacing(4f);
        StringComponent title = new StringComponent(category.getName().toUpperCase(Locale.ROOT));
        title.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        title.setProperty(UIElement.IsHitTestVisibleProperty, false);
        title.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundHeaderColor);
        layout.addChild(title);
        StackPanelComponent rows = new StackPanelComponent();
        rows.setSpacing(2f);
        modules.stream().filter(module -> module.getCategory().equals(category))
                .sorted(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER))
                .forEach(module -> {
                    ModuleComponent row = new ModuleComponent();
                    row.setProperty(ModuleComponent.ModuleProperty, module);
                    rows.addChild(row);
                });
        ScrollComponent scroll = new ScrollComponent();
        scroll.setProperty(UIElement.MaxHeightProperty, Math.max(50f, maxHeight));
        scroll.setContent(rows);
        layout.addChild(scroll);
        setContent(layout);
    }
}
