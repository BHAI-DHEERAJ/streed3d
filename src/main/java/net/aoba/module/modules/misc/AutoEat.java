/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.misc;

import net.aoba.Aoba;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.TickListener;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** Uses food from the hotbar and restores the previously selected slot. */
public class AutoEat extends Module implements TickListener {
    private final FloatSetting hunger = FloatSetting.builder().id("autoeat_hunger").displayName("Hunger")
            .description("Start eating at or below this food level.").defaultValue(10f).minValue(1f).maxValue(19f).step(1f).build();
    private final BooleanSetting swapBack = BooleanSetting.builder().id("autoeat_swap_back").displayName("Swap Back")
            .description("Restore the previous slot after eating.").defaultValue(true).build();
    private int previousSlot = -1;
    private int foodSlot = -1;
    private boolean eating;
    public AutoEat() {
        super("AutoEat");
        setCategory(Category.of("Misc"));
        setDescription("Automatically eats hotbar food when hungry.");
        addSettings(hunger, swapBack);
    }
    public void setHunger(int value) { hunger.setValue((float) value); }
    @Override public void onEnable() { Aoba.getInstance().eventManager.AddListener(TickListener.class, this); }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        stopEating();
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null || MC.gui.screen() != null) { stopEating(); return; }
        if (eating) {
            if (MC.player.getInventory().getSelectedSlot() != foodSlot || !isFood(MC.player.getInventory().getItem(foodSlot))
                    || !MC.player.getFoodData().needsFood()) { stopEating(); return; }
            MC.options.keyUse.setDown(true);
            return;
        }
        if (MC.player.getFoodData().getFoodLevel() > hunger.getValue() || MC.player.isUsingItem()) return;
        int best = -1, nutrition = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = MC.player.getInventory().getItem(i);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (!stack.isEmpty() && food != null && food.nutrition() > nutrition) {
                best = i;
                nutrition = food.nutrition();
            }
        }
        if (best < 0) return;
        previousSlot = MC.player.getInventory().getSelectedSlot();
        foodSlot = best;
        MC.player.getInventory().setSelectedSlot(best);
        eating = true;
        MC.options.keyUse.setDown(true);
    }
    private static boolean isFood(ItemStack stack) { return !stack.isEmpty() && stack.get(DataComponents.FOOD) != null; }
    private void stopEating() {
        if (!eating) return;
        MC.options.keyUse.setDown(false);
        if (MC.player != null && swapBack.getValue() && previousSlot >= 0
                && MC.player.getInventory().getSelectedSlot() == foodSlot)
            MC.player.getInventory().setSelectedSlot(previousSlot);
        eating = false;
        previousSlot = foodSlot = -1;
    }
}
