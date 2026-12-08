/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.misc;

import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.EnumSetting;
import net.aoba.settings.types.FloatSetting;

/** Appearance preferences; they apply even when this configuration entry is disabled. */
public final class ClickGui extends Module {
    public enum Theme { Dark, Midnight, Purple }
    public enum Font { Lato, Helvetica }
    public static final EnumSetting<Theme> theme = EnumSetting.<Theme>builder().id("clickgui_theme")
            .displayName("Theme").description("Category panel color theme.").defaultValue(Theme.Dark).build();
    public static final EnumSetting<Font> font = EnumSetting.<Font>builder().id("clickgui_font")
            .displayName("Font").description("Category panel font.").defaultValue(Font.Lato).build();
    public static final FloatSetting fontSize = FloatSetting.builder().id("clickgui_font_size").displayName("Font size")
            .description("Category and module text size.").defaultValue(9f).minValue(7f).maxValue(16f).step(1f).build();
    public static final FloatSetting columnWidth = FloatSetting.builder().id("clickgui_column_width").displayName("Column width")
            .description("Width of category panels in screen pixels.").defaultValue(126f).minValue(72f).maxValue(240f).step(2f).build();
    public ClickGui() {
        super("ClickGUI"); setCategory(Category.of("Misc"));
        setDescription("Configure category panel appearance. Right-click or use the gear for settings.");
        addSettings(theme, font, fontSize, columnWidth);
    }
    @Override public void onEnable() { }
    @Override public void onDisable() { }
    @Override public void onToggle() { }
}
