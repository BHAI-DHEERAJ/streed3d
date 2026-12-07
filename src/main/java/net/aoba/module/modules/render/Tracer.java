/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.aoba.Aoba;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.ShaderSetting;
import net.aoba.utils.Interpolation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class Tracer extends Module implements Render3DListener {
    // Retained for compatibility with the upstream BlockESP implementation.
    public enum TracerMode { Stem, Fill }
    public enum TracerTarget { Head, Body, Feet }
    private final FloatSetting range = FloatSetting.builder().id("tracer_range").displayName("Range")
            .description("Maximum entity distance.").defaultValue(96f).minValue(8f).maxValue(256f).step(8f).build();
    private final FloatSetting lines = FloatSetting.builder().id("tracer_lines").displayName("Max Lines")
            .description("Maximum number of tracers.").defaultValue(50f).minValue(1f).maxValue(200f).step(1f).build();
    private final ShaderSetting color = ShaderSetting.builder().id("tracer_color_player").displayName("Color")
            .description("Tracer color.").defaultValue(Shader.solid(new Color(0.5f, 0.7f, 1f, 1f))).build();
    public Tracer() {
        super("Tracer"); setCategory(Category.of("Render")); setDescription("Draws lines to nearby living entities.");
        addSettings(range, lines, color);
    }
    @Override public void onEnable() { Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this); }
    @Override public void onDisable() { Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this); }
    @Override public void onToggle() { }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null) return;
        Entity camera = MC.getCameraEntity() == null ? MC.player : MC.getCameraEntity();
        Vec3 start = camera.getEyePosition().add(camera.getViewVector(1f));
        List<Entity> targets = new ArrayList<>(Aoba.getInstance().entityManager.getEntities());
        targets.removeIf(e -> !(e instanceof LivingEntity) || e == MC.player || e == camera || !e.isAlive()
                || MC.player.distanceToSqr(e) > range.getValueSqr());
        targets.sort(Comparator.comparingDouble(MC.player::distanceToSqr));
        for (int i = 0; i < Math.min(lines.getValue().intValue(), targets.size()); i++) {
            Entity entity = targets.get(i);
            Vec3 position = Interpolation.interpolateEntity(entity).add(0, entity.getBbHeight() / 2, 0);
            event.getRenderer().drawLine(start, position, color.getValue());
        }
    }
}
