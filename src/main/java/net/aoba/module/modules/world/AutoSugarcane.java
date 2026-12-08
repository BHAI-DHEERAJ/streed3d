/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.world;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import net.aoba.Aoba;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.GuiManager;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.world.sugarcane.SugarcanePolicy;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Harvests the second cane block only, allowing Minecraft to drop higher sections. */
public final class AutoSugarcane extends Module implements TickListener, Render2DListener {
    private static final int BLOCKS_PER_TICK = 2000, RETRY_TICKS = 100, COLLECTION_WAIT = 80;
    private final FloatSetting radius = number("radius", "Scan radius", "Scan radius in blocks.", 6, 3, 16, 1);
    private final FloatSetting distance = number("distance", "Maximum harvest distance", "Maximum eye-to-block distance, capped at four blocks.", 4, 1, 4, 0.25f);
    private final FloatSetting delay = number("delay", "Harvest delay (ticks)", "Minimum ticks between attempts; zero uses a safe minimum.", 5, 0, 100, 1);
    private final BooleanSetting full = flag("full", "Pause if inventory full", true);
    private final BooleanSetting durability = flag("durability", "Pause for low durability", true);
    private final FloatSetting durabilityLimit = number("durability_limit", "Minimum durability %", "Pause at or below this remaining percentage.", 10, 1, 50, 1);
    private final BooleanSetting collect = flag("collect", "Wait for collection", true);
    private final BooleanSetting useCenter = flag("center_enabled", "Use target coordinates", false);
    private final FloatSetting targetX = number("target_x", "Target X", "Optional farm center X coordinate.", 0, -30000000, 30000000, 1);
    private final FloatSetting targetZ = number("target_z", "Target Z", "Optional farm center Z coordinate.", 0, -30000000, 30000000, 1);
    private final FloatSetting price = number("price", "Price per cane", "Estimated value per collected sugarcane; set to zero to disable.", 0, 0, 100000, 1);
    private final BooleanSetting panel = flag("panel", "Status HUD", true);
    private final Map<BlockPos, Long> recentlyTried = new HashMap<>();
    private Object world;
    private BlockPos origin, best, awaiting;
    private double bestDistance;
    private int cursor, scanRadius, cooldown, waitTicks, beforeInventory;
    private long ticks, startNanos, harvested, collected;
    private String status = "Scanning";
    private static FloatSetting number(String id, String name, String description, float initial, float min, float max, float step) {
        return FloatSetting.builder().id("autosugarcane_" + id).displayName(name).description(description)
                .defaultValue(initial).minValue(min).maxValue(max).step(step).build();
    }
    private static BooleanSetting flag(String id, String name, boolean value) {
        return BooleanSetting.builder().id("autosugarcane_" + id).displayName(name).description(name).defaultValue(value).build();
    }
    public AutoSugarcane() {
        super("AutoSugarcane"); setCategory(Category.of("World"));
        setDescription("Harvests the second sugarcane block, preserving the bottom. Collection requires player pickup.");
        addSettings(radius, distance, delay, full, durability, durabilityLimit, collect, useCenter, targetX, targetZ, price, panel);
    }
    @Override public void onEnable() {
        reset(); startNanos = System.nanoTime(); harvested = collected = 0; beforeInventory = -1;
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this); reset();
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    private void reset() { world = null; origin = best = awaiting = collectionPoint = null; recentlyTried.clear(); cursor = cooldown = waitTicks = 0; beforeInventory = -1; ticks = 0; status = "Scanning"; }
    private boolean cane(BlockPos p) { return MC.level.getBlockState(p).is(Blocks.SUGAR_CANE); }
    private boolean safeTarget(BlockPos p) {
        BlockPos lower = p.below(), ground = lower.below();
        boolean targetLoaded = MC.level.hasChunkAt(p), lowerLoaded = MC.level.hasChunkAt(lower), groundLoaded = MC.level.hasChunkAt(ground);
        return SugarcanePolicy.mayHarvest(targetLoaded && cane(p), lowerLoaded, lowerLoaded && cane(lower), groundLoaded, groundLoaded && cane(ground));
    }
    private int inventoryCount() {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = MC.player.getInventory().getItem(i);
            if (stack.is(Items.SUGAR_CANE)) count += stack.getCount();
        }
        return count;
    }
    private boolean inventoryHasSpace() {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = MC.player.getInventory().getItem(i);
            if (stack.isEmpty() || (stack.is(Items.SUGAR_CANE) && stack.getCount() < stack.getMaxStackSize())) return true;
        }
        return false;
    }
    private boolean lowDurability() {
        ItemStack stack = MC.player.getMainHandItem();
        return stack.isDamageableItem() && stack.getMaxDamage() > 0
                && (stack.getMaxDamage() - stack.getDamageValue()) * 100.0 / stack.getMaxDamage() <= durabilityLimit.getValue();
    }
    private BlockHitResult visibleHit(BlockPos pos) {
        Vec3 eye = MC.player.getEyePosition(), end = Vec3.atCenterOf(pos);
        if (eye.distanceToSqr(end) > distance.getValueSqr()) return null;
        BlockHitResult hit = MC.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos) ? hit : null;
    }
    private boolean inFarm(BlockPos pos) {
        if (!useCenter.getValue()) return true;
        double dx = pos.getX() + 0.5 - targetX.getValue(), dz = pos.getZ() + 0.5 - targetZ.getValue();
        return dx * dx + dz * dz <= radius.getValueSqr();
    }
    private boolean dropNearby(BlockPos harvest) {
        for (Entity entity : Aoba.getInstance().entityManager.getEntities()) {
            if (entity instanceof ItemEntity item && !item.isRemoved() && item.getItem().is(Items.SUGAR_CANE)
                    && item.position().distanceToSqr(Vec3.atCenterOf(harvest)) <= 25) return true;
        }
        return false;
    }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null || MC.gameMode == null) { reset(); return; }
        if (world != MC.level) { reset(); world = MC.level; startNanos = System.nanoTime(); harvested = collected = 0; }
        ticks++;
        int current = inventoryCount();
        if (beforeInventory >= 0 && current > beforeInventory) collected += current - beforeInventory;
        beforeInventory = current;
        if (!MC.player.isAlive() || MC.gui.screen() != null || Aoba.getInstance().guiManager.isClickGuiOpen()
                || !MC.isWindowActive() || MC.options.keyAttack.isDown() || Aoba.getInstance().moduleManager.autoMine.state.getValue()) {
            status = "Paused: input or screen"; return;
        }
        if (full.getValue() && !inventoryHasSpace()) { status = "Paused: inventory full"; return; }
        if (durability.getValue() && lowDurability()) { status = "Paused: low durability"; return; }
        if (awaiting != null) {
            if (!MC.level.hasChunkAt(awaiting)) { awaiting = null; waitTicks = 0; }
            else if (!cane(awaiting)) {
                harvested++;
                BlockPos harvestedAt = awaiting;
                awaiting = null;
                if (collect.getValue()) { collectionPoint = harvestedAt; waitTicks = COLLECTION_WAIT; }
            } else if (--waitTicks <= 0) {
                awaiting = null; status = "Harvest unconfirmed";
            } else { status = "Waiting for block update"; return; }
        }
        if (collectionPoint != null && waitTicks > 0) {
            waitTicks--;
            if (dropNearby(collectionPoint) || waitTicks > COLLECTION_WAIT - 15) {
                status = "Collect drops: walk nearby"; return;
            }
            collectionPoint = null; waitTicks = 0;
        } else collectionPoint = null;
        if (cooldown > 0) { cooldown--; status = "Harvest delay"; return; }
        Iterator<Map.Entry<BlockPos, Long>> iterator = recentlyTried.entrySet().iterator();
        while (iterator.hasNext()) if (iterator.next().getValue() <= ticks) iterator.remove();
        int r = radius.getValue().intValue();
        if (origin != null && (origin.distSqr(MC.player.blockPosition()) > 4 || r != scanRadius)) origin = null;
        if (origin == null) { origin = MC.player.blockPosition(); scanRadius = r; cursor = 0; best = null; bestDistance = Double.MAX_VALUE; }
        int width = 2 * r + 1, total = width * width * width, end = Math.min(total, cursor + BLOCKS_PER_TICK);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (cursor < end) {
            int i = cursor++;
            p.set(origin.getX() + i % width - r, origin.getY() + i / (width * width) - r, origin.getZ() + (i / width) % width - r);
            if (!MC.level.hasChunkAt(p) || !inFarm(p) || recentlyTried.containsKey(p) || !safeTarget(p)) continue;
            double dist = MC.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(p));
            if (dist < bestDistance && dist <= distance.getValueSqr() && visibleHit(p) != null) { best = p.immutable(); bestDistance = dist; }
        }
        status = "Scanning";
        if (cursor < total) return;
        BlockPos target = best; origin = null; best = null;
        if (target == null) { status = "No reachable mature cane"; cooldown = 10; return; }
        // Re-check both lower blocks and visibility immediately before the only break operation.
        BlockHitResult hit = safeTarget(target) && inFarm(target) ? visibleHit(target) : null;
        if (hit == null) return;
        recentlyTried.put(target, ticks + RETRY_TICKS);
        if (!MC.gameMode.startDestroyBlock(target, hit.getDirection())) {
            status = "Harvest rejected"; cooldown = RETRY_TICKS; return;
        }
        MC.player.swing(InteractionHand.MAIN_HAND, MC.player.getMainHandItem().getAttackAnimation(), false);
        awaiting = target; waitTicks = 20; cooldown = Math.max(2, delay.getValue().intValue()); status = "Harvesting";
    }
    private BlockPos collectionPoint;
    @Override public void onRender(Render2DEvent event) {
        if (!panel.getValue() || MC.player == null || MC.level == null || world != MC.level) return;
        double hours = Math.max(1.0 / 3600, (System.nanoTime() - startNanos) / 3_600_000_000_000.0);
        String text = String.format(Locale.ROOT, "Sugarcane: %s | harvested %d | collected %d (%.0f/h) | est. %.0f",
                status, harvested, collected, collected / hours, collected * price.getValue());
        event.getRenderer().drawString(text, 8, 200, GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
    }
}
