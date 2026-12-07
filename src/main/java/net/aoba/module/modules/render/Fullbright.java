/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.FloatSetting;

/** Brightens the rendered world without modifying the user's saved gamma option. */
public class Fullbright extends Module {
    private final FloatSetting brightness = FloatSetting.builder().id("fullbright_brightness")
            .displayName("Brightness")
            .description("Brightness boost while Fullbright is enabled.")
            .defaultValue(16f).minValue(1f).maxValue(100f).step(1f).build();

    public Fullbright() {
        super("Fullbright");
        setCategory(Category.of("Render"));
        setDescription("Brightens dark areas without changing your saved brightness.");
        addSetting(brightness);
    }

    public double getBrightness() { return brightness.getValue(); }
    @Override public void onEnable() { }
    @Override public void onDisable() { }
    @Override public void onToggle() { }
}
