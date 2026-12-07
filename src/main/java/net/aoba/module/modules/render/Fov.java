/* CypherV6, based on Aoba Client. GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import net.aoba.Aoba;
import net.aoba.event.events.TickEvent.Pre;
import net.aoba.event.events.TickEvent.Post;
import net.aoba.event.listeners.TickListener;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.FloatSetting;

public class Fov extends Module implements TickListener {
    private final FloatSetting value = FloatSetting.builder().id("cypherv6_fov").displayName("FOV")
            .description("Field of view while enabled.").defaultValue(90f).minValue(30f).maxValue(110f).step(1f).build();
    public Fov() {
        super("FOV");
        setCategory(Category.of("Render"));
        setDescription("Sets a custom field of view.");
        addSetting(value);
    }
    @Override public void onEnable() {
        FovControl.setFov(true, value.getValue());
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        FovControl.setFov(false, value.getValue());
    }
    @Override public void onToggle() { }
    @Override public void onTick(Pre event) { }
    @Override public void onTick(Post event) { FovControl.setFov(true, value.getValue()); }
}
