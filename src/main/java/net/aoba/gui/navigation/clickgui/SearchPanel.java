/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.List;
import net.aoba.gui.UIElement;
import net.aoba.gui.colors.Color;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.components.TextBoxComponent;
import net.aoba.gui.components.RectangleComponent;
import net.aoba.gui.navigation.windows.AntiCheatWindow;
import net.aoba.Aoba;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.ResizeMode;
import net.aoba.gui.types.Thickness;
import net.aoba.rendering.shaders.Shader;

/** Search is shared across all category panels. */
public final class SearchPanel extends Window {
    private final AntiCheatWindow antiCheat = new AntiCheatWindow();
    private boolean antiCheatOpen;
    public SearchPanel(List<CategoryPanel> panels) {
        super("column_search", 10, Math.max(8, MC.getWindow().getScreenHeight() - 80), 190, 72);
        resizeMode = ResizeMode.None;
        setProperty(UIElement.MinWidthProperty, 100f); setProperty(UIElement.MinHeightProperty, 45f);
        setProperty(UIElement.PaddingProperty, new Thickness(4f));
        unbindProperty(UIElement.BackgroundProperty); unbindProperty(UIElement.BorderProperty);
        unbindProperty(UIElement.CornerRadiusProperty);
        setProperty(UIElement.BackgroundProperty, GuiStyle.solid(GuiStyle.PANEL));
        setProperty(UIElement.BorderProperty, GuiStyle.solid(GuiStyle.LINE));
        setProperty(UIElement.CornerRadiusProperty, GuiStyle.RADIUS_PANEL);
        setProperty(UIElement.PaddingProperty, new Thickness(7f));
        StackPanelComponent stack = new StackPanelComponent(); stack.setSpacing(2f);
        StringComponent title = new StringComponent("SEARCH");
        title.setProperty(StringComponent.FontSizeProperty, 9f);
        title.setProperty(UIElement.ForegroundProperty, GuiStyle.solid(GuiStyle.TEXT_DIM));
        title.setProperty(UIElement.IsHitTestVisibleProperty, false); stack.addChild(title);
        TextBoxComponent search = new TextBoxComponent();
        search.setProperty(TextBoxComponent.PlaceholderText, "Search modules...");
        search.setProperty(TextBoxComponent.FontSizeProperty, 10f);
        search.setOnTextChanged(text -> panels.forEach(p -> p.filter(text)));
        stack.addChild(search);
        RectangleComponent button = new RectangleComponent();
        button.unbindProperty(UIElement.CornerRadiusProperty); button.setProperty(UIElement.CornerRadiusProperty, 3f);
        StringComponent label = new StringComponent("ANTI-CHEAT SETTINGS  >");
        label.setProperty(StringComponent.FontSizeProperty, 8f);
        label.setProperty(UIElement.ForegroundProperty, GuiStyle.solid(GuiStyle.TEXT_DIM));
        label.setProperty(UIElement.IsHitTestVisibleProperty, false);
        button.setContent(label);
        antiCheat.setOnClose(() -> antiCheatOpen = false);
        button.setOnClicked(e -> {
            if (e.button != MouseButton.LEFT || e.action != MouseAction.DOWN) return;
            if (antiCheatOpen) antiCheat.close();
            else { antiCheatOpen = true; Aoba.getInstance().guiManager.addWindow(antiCheat, "Modules"); }
            e.cancel();
        });
        stack.addChild(button); setContent(stack);
    }
}
