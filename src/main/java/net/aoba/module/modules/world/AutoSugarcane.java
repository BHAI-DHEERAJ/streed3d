/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.world;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.aoba.Aoba;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.events.GameLeftEvent;
import net.aoba.event.listeners.GameLeftListener;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.GuiManager;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.world.sugarcane.SugarcanePolicy;
import net.aoba.module.modules.world.sugarcane.GroundPathfinder;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.level.block.Block;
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
public final class AutoSugarcane extends Module implements TickListener, Render2DListener, GameLeftListener {
    private static final int BLOCKS_PER_TICK = 2000, RETRY_TICKS = 100, COLLECTION_WAIT = 200;
    private final FloatSetting radius = number("radius", "Scan radius", "Scan radius in blocks.", 6, 3, 16, 1);
    private final FloatSetting distance = number("distance", "Maximum harvest distance", "Maximum eye-to-block distance, capped at four blocks.", 4, 1, 4, 0.25f);
    private final FloatSetting delay = number("delay", "Harvest delay (ticks)", "Minimum ticks between attempts; zero uses a safe minimum.", 5, 0, 100, 1);
    private final BooleanSetting walk = flag("walk", "Walk to cane and drops", true);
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
    private GroundPathfinder pathfinder;
    private List<GroundPathfinder.Cell> path = List.of();
    private BlockPos walkingGoal;
    private boolean collectingPath, syntheticForward;
    private int pathIndex, pathY, stuckTicks;
    private Vec3 lastWalkPosition;
    private static FloatSetting number(String id, String name, String description, float initial, float min, float max, float step) {
        return FloatSetting.builder().id("autosugarcane_" + id).displayName(name).description(description)
                .defaultValue(initial).minValue(min).maxValue(max).step(step).build();
    }
    private static BooleanSetting flag(String id, String name, boolean value) {
        return BooleanSetting.builder().id("autosugarcane_" + id).displayName(name).description(name).defaultValue(value).build();
    }
    public AutoSugarcane() {
        super("AutoSugarcane"); setCategory(Category.of("World"));
        setDescription("Walks on safe level ground to harvest sugarcane and collect reachable drops.");
        addSettings(radius, distance, delay, walk, full, durability, durabilityLimit, collect, useCenter, targetX, targetZ, price, panel);
    }
    @Override public void onEnable() {
        reset(); startNanos = System.nanoTime(); harvested = collected = 0; beforeInventory = -1;
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(GameLeftListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(GameLeftListener.class, this); reset();
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onGameLeft(GameLeftEvent event) { reset(); }
    private void reset() { stopWalking(); world = null; origin = best = awaiting = collectionPoint = null; recentlyTried.clear(); cursor = cooldown = waitTicks = 0; beforeInventory = -1; ticks = 0; status = "Scanning"; }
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
    private ItemEntity nearestDrop(BlockPos harvest) {
        ItemEntity bestItem = null; double bestDist = Double.MAX_VALUE;
        for (Entity entity : Aoba.getInstance().entityManager.getEntities()) {
            if (entity instanceof ItemEntity item && !item.isRemoved() && item.getItem().is(Items.SUGAR_CANE)
                    && item.position().distanceToSqr(Vec3.atCenterOf(harvest)) <= 25) {
                double dist = item.position().distanceToSqr(MC.player.position());
                if (dist < bestDist) { bestItem = item; bestDist = dist; }
            }
        }
        return bestItem;
    }
    private void releaseForward() {
        if (!syntheticForward) return;
        syntheticForward = false;
        MC.options.keyUp.setDown(false);
        if (MC.isWindowActive() && MC.gui.screen() == null && !Aoba.getInstance().guiManager.isClickGuiOpen())
            KeyMapping.setAll();
    }
    private void stopWalking() {
        releaseForward(); pathfinder = null; path = List.of(); walkingGoal = null;
        pathIndex = stuckTicks = 0; lastWalkPosition = null;
    }
    private boolean safeFloor(GroundPathfinder.Cell cell) {
        BlockPos feet = new BlockPos(cell.x(), pathY, cell.z()), floor = feet.below(), head = feet.above();
        if (!MC.level.hasChunkAt(feet) || !MC.level.hasChunkAt(floor) || !MC.level.hasChunkAt(head)) return false;
        var f = MC.level.getBlockState(floor); var a = MC.level.getBlockState(feet); var b = MC.level.getBlockState(head);
        if (!a.isAir() || !b.isAir() || !f.getFluidState().isEmpty() || f.is(Blocks.MAGMA_BLOCK)
                || f.is(Blocks.CACTUS) || f.is(Blocks.FARMLAND) || f.is(Blocks.SOUL_SAND)
                || f.is(Blocks.HONEY_BLOCK) || f.is(Blocks.SLIME_BLOCK)) return false;
        return Block.isShapeFullBlock(f.getCollisionShape(MC.level, floor));
    }
    private boolean walkGoal(GroundPathfinder.Cell cell) {
        Vec3 eye = new Vec3(cell.x() + 0.5, pathY + MC.player.getEyeHeight(), cell.z() + 0.5);
        if (collectingPath) return new Vec3(cell.x()+0.5, pathY, cell.z()+0.5).distanceToSqr(Vec3.atCenterOf(walkingGoal)) <= 2.25;
        Vec3 end = Vec3.atCenterOf(walkingGoal);
        if (eye.distanceToSqr(end) > Math.pow(Math.max(0.5, distance.getValue() - 0.2), 2)) return false;
        BlockHitResult hit = MC.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(walkingGoal);
    }
    private void startWalking(BlockPos goal, boolean collectDrop) {
        stopWalking(); walkingGoal = goal; collectingPath = collectDrop; pathY = MC.player.blockPosition().getY();
        BlockPos start = MC.player.blockPosition();
        pathfinder = new GroundPathfinder(new GroundPathfinder.Cell(start.getX(), start.getZ()),
                Math.min(24, radius.getValue().intValue() + 4), 2048);
    }
    /** Returns true while pathfinding or walking; false after arrival or failure. */
    private boolean walkTick() {
        if (walkingGoal == null) return false;
        if (!MC.player.onGround() || MC.player.blockPosition().getY() != pathY) {
            stopWalking(); status = "Walk stopped: uneven ground"; return false;
        }
        if (!collectingPath && (!MC.level.hasChunkAt(walkingGoal) || !safeTarget(walkingGoal) || !inFarm(walkingGoal))) {
            stopWalking(); return false;
        }
        if (pathfinder != null) {
            releaseForward();
            var result = pathfinder.step(128, this::safeFloor, this::walkGoal);
            if (result == GroundPathfinder.Result.SEARCHING) { status = "Finding walking path"; return true; }
            if (result == GroundPathfinder.Result.NO_PATH) {
                if (!collectingPath) recentlyTried.put(walkingGoal, ticks + RETRY_TICKS);
                stopWalking(); status = "No safe walking path"; cooldown = 20; return false;
            }
            path = pathfinder.path(); pathfinder = null; pathIndex = 0;
        }
        if (pathIndex >= path.size()) { stopWalking(); return false; }
        GroundPathfinder.Cell next = path.get(pathIndex);
        if (!safeFloor(next)) { stopWalking(); status = "Walk stopped: path changed"; cooldown = 20; return false; }
        double dx = next.x() + 0.5 - MC.player.getX(), dz = next.z() + 0.5 - MC.player.getZ();
        if (dx*dx + dz*dz < 0.12) {
            releaseForward(); pathIndex++; stuckTicks = 0; lastWalkPosition = null;
            if (pathIndex >= path.size()) { stopWalking(); return false; }
            return true;
        }
        Vec3 now = MC.player.position();
        if (lastWalkPosition != null && now.distanceToSqr(lastWalkPosition) < 0.0004) stuckTicks++; else stuckTicks = 0;
        lastWalkPosition = now;
        if (stuckTicks >= 30) {
            if (!collectingPath) recentlyTried.put(walkingGoal, ticks + RETRY_TICKS);
            stopWalking(); status = "Walk stopped: blocked"; cooldown = 20; return false;
        }
        MC.player.setYRot((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90));
        MC.options.keyUp.setDown(true); syntheticForward = true;
        status = collectingPath ? "Walking to drops" : "Walking to cane"; return true;
    }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null || MC.gameMode == null) { reset(); return; }
        if (world != MC.level) { reset(); world = MC.level; startNanos = System.nanoTime(); harvested = collected = 0; }
        ticks++;
        int current = inventoryCount();
        if (beforeInventory >= 0 && current > beforeInventory) collected += current - beforeInventory;
        beforeInventory = current;
        if (!MC.player.isAlive() || MC.gui.screen() != null || Aoba.getInstance().guiManager.isClickGuiOpen()
                || !MC.isWindowActive() || !MC.mouseHandler.isMouseGrabbed() || MC.options.keyAttack.isDown()
                || MC.options.keyDown.isDown() || MC.options.keyLeft.isDown() || MC.options.keyRight.isDown()
                || MC.options.keyJump.isDown() || MC.options.keyShift.isDown() || (!syntheticForward && MC.options.keyUp.isDown())
                || Aoba.getInstance().moduleManager.autoMine.state.getValue()
                || Aoba.getInstance().moduleManager.copyME.state.getValue() || Aoba.getInstance().moduleManager.freecam.state.getValue()) {
            stopWalking(); status = "Paused: input, screen or conflicting module"; return;
        }
        if (full.getValue() && !inventoryHasSpace()) { stopWalking(); status = "Paused: inventory full"; return; }
        if (durability.getValue() && lowDurability()) { stopWalking(); status = "Paused: low durability"; return; }
        if (!walk.getValue() && walkingGoal != null) stopWalking();
        if (walkingGoal != null && walkTick()) return;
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
            ItemEntity item = nearestDrop(collectionPoint);
            if (item != null && walk.getValue() && item.position().distanceToSqr(MC.player.position()) > 2.25) {
                startWalking(item.blockPosition(), true);
                if (walkTick()) return;
            }
            if (item != null || waitTicks > COLLECTION_WAIT - 15) { status = "Waiting for pickup"; return; }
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
            if (dist < bestDistance && (walk.getValue() || (dist <= distance.getValueSqr() && visibleHit(p) != null))) { best = p.immutable(); bestDistance = dist; }
        }
        status = "Scanning";
        if (cursor < total) return;
        BlockPos target = best; origin = null; best = null;
        if (target == null) { status = "No reachable mature cane"; cooldown = 10; return; }
        // Re-check both lower blocks and visibility immediately before the only break operation.
        BlockHitResult hit = safeTarget(target) && inFarm(target) ? visibleHit(target) : null;
        if (hit == null) {
            if (walk.getValue() && safeTarget(target)) { startWalking(target, false); walkTick(); }
            return;
        }
        stopWalking();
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
