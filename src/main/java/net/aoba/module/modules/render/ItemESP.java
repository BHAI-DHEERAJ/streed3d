/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import net.aoba.Aoba;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.ShaderSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;

public class ItemESP extends Module implements Render3DListener {
    private final ShaderSetting color = ShaderSetting.builder().id("itemesp_color").displayName("Color")
            .description("Item outline color.").defaultValue(Shader.solid(new Color(0f, 1f, 1f, 0.3f))).build();
    private final FloatSetting range = FloatSetting.builder().id("itemesp_range").displayName("Range")
            .description("Maximum item distance.").defaultValue(100f).minValue(5f).maxValue(256f).step(5f).build();
    private final FloatSetting thickness = FloatSetting.builder().id("itemesp_linethickness").displayName("Line Thickness")
            .description("Width of the box outline.").defaultValue(2f).minValue(0.5f).maxValue(5f).step(0.5f).build();
    public ItemESP() {
        super("ItemESP"); setCategory(Category.of("Render")); setDescription("Highlights dropped items.");
        addSettings(color, range, thickness);
    }
    @Override public void onEnable() { Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this); }
    @Override public void onDisable() { Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this); }
    @Override public void onToggle() { }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null) return;
        for (Entity entity : Aoba.getInstance().entityManager.getEntities())
            if (entity instanceof ItemEntity && !entity.isRemoved() && MC.player.distanceToSqr(entity) <= range.getValueSqr())
                event.getRenderer().drawBox(entity.getBoundingBox(), color.getValue(), thickness.getValue());
    }
}
