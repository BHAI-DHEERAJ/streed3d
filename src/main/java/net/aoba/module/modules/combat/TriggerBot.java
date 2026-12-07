/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.combat;

import net.aoba.Aoba;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.TickListener;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.utils.entity.EntityUtils;
import net.aoba.utils.player.InteractionUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** Attacks the living entity under the crosshair when the attack is charged. */
public class TriggerBot extends Module implements TickListener {
    private final BooleanSetting holdAttack = BooleanSetting.builder().id("triggerbot_trigger_on_click")
            .displayName("Hold Attack").description("Only attack while the attack key is held.").defaultValue(false).build();
    private final BooleanSetting playersOnly = BooleanSetting.builder().id("triggerbot_players_only")
            .displayName("Players Only").description("Only target players.").defaultValue(true).build();
    private final FloatSetting range = FloatSetting.builder().id("triggerbot_radius").displayName("Range")
            .description("Maximum distance to the target.").defaultValue(3f).minValue(1f).maxValue(6f).step(0.1f).build();
    public TriggerBot() {
        super("Triggerbot");
        setCategory(Category.of("Combat"));
        setDescription("Attacks the entity under your crosshair when ready.");
        addSettings(holdAttack, playersOnly, range);
    }
    @Override public void onEnable() { Aoba.getInstance().eventManager.AddListener(TickListener.class, this); }
    @Override public void onDisable() { Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this); }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null || MC.gameMode == null || MC.gui.screen() != null) return;
        if (holdAttack.getValue() && !MC.options.keyAttack.isDown()) return;
        if (MC.player.getAttackStrengthScale(1f) < 1f || !(MC.hitResult instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target) || target == MC.player || !target.isAlive()
                || target.isInvisible() || target.isSpectator()) return;
        if (playersOnly.getValue() && !(target instanceof Player)) return;
        if (target instanceof Player player && EntityUtils.isFriend(player)) return;
        if (MC.player.distanceToSqr(target) > range.getValueSqr()) return;
        InteractionUtils.attack(target);
    }
}
