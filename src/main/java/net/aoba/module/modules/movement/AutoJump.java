/* CypherV6, based on Aoba Client. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.movement;

import net.aoba.Aoba;
import net.aoba.event.events.TickEvent.Post;
import net.aoba.event.events.TickEvent.Pre;
import net.aoba.event.listeners.TickListener;
import net.aoba.module.Category;
import net.aoba.module.Module;

/** Jumps automatically while moving on the ground. */
public class AutoJump extends Module implements TickListener {
    public AutoJump() {
        super("AutoJump");
        setCategory(Category.of("Movement"));
        setDescription("Automatically jumps while moving forward.");
    }

    @Override
    public void onEnable() {
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
    }

    @Override
    public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
    }

    @Override public void onToggle() { }
    @Override public void onTick(Post event) { }
    @Override public void onTick(Pre event) {
        if (MC.player != null && MC.level != null && MC.options.keyUp.isDown() && MC.player.onGround())
            MC.player.jumpFromGround();
    }
}
