/* CypherV6, based on Aoba Client. GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import net.aoba.Aoba;
import net.aoba.event.events.TickEvent.Post;
import net.aoba.event.events.TickEvent.Pre;
import net.aoba.event.listeners.TickListener;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.FloatSetting;

public class Zoom extends Module implements TickListener {
    private final FloatSetting zoomFactor = FloatSetting.builder().id("zoom_factor").displayName("Factor")
            .description("Zoom multiplier.").defaultValue(2f).minValue(1f).maxValue(3.6f).step(0.1f).build();
    public Zoom() {
        super("Zoom");
        setCategory(Category.of("Render"));
        setDescription("Zooms the camera.");
        addSetting(zoomFactor);
    }
    @Override public void onEnable() {
        FovControl.setZoom(true, zoomFactor.getValue());
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        FovControl.setZoom(false, zoomFactor.getValue());
    }
    @Override public void onToggle() { }
    @Override public void onTick(Pre event) { }
    @Override public void onTick(Post event) { FovControl.setZoom(true, zoomFactor.getValue()); }
}
