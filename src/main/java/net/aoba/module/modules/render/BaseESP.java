/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.List;
import net.aoba.Aoba;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.GuiManager;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.ShaderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Independent container overview using only already loaded block entities. */
public final class BaseESP extends Module implements TickListener, Render3DListener, Render2DListener {
    private record Marker(BlockPos pos, boolean hopper) { }
    private static final int MAX_MARKERS = 512;
    private final FloatSetting range = FloatSetting.builder().id("baseesp_range").displayName("Range")
            .description("Maximum distance for containers.").defaultValue(64f).minValue(16f).maxValue(128f).step(8f).build();
    private final ShaderSetting containerColor = ShaderSetting.builder().id("baseesp_containers_color").displayName("Container Color")
            .description("Container marker color.").defaultValue(Shader.solid(new Color(80, 170, 255, 180))).build();
    private final ShaderSetting hopperColor = ShaderSetting.builder().id("baseesp_hoppers_color").displayName("Hopper Color")
            .description("Hopper marker color.").defaultValue(Shader.solid(new Color(255, 176, 75, 180))).build();
    private final BooleanSetting chests = flag("baseesp_chests", "Chests");
    private final BooleanSetting barrels = flag("baseesp_barrels", "Barrels");
    private final BooleanSetting shulkers = flag("baseesp_shulkers", "Shulker boxes");
    private final BooleanSetting hoppers = flag("baseesp_hoppers", "Hoppers");
    private final BooleanSetting other = flag("baseesp_other", "Dispensers and droppers");
    private final BooleanSetting panel = flag("baseesp_panel", "Count panel");
    private Object world;
    private BlockPos scanOrigin;
    private int chunkRadius, scanIndex, cooldown;
    private final List<Marker> pending = new ArrayList<>();
    private List<Marker> markers = List.of();

    private static BooleanSetting flag(String id, String name) {
        return BooleanSetting.builder().id(id).displayName(name).description("Show " + name.toLowerCase(java.util.Locale.ROOT) + ".").defaultValue(true).build();
    }
    public BaseESP() {
        super("BaseESP"); setCategory(Category.of("Render"));
        setDescription("Counts and highlights loaded containers and hoppers.");
        addSettings(range, containerColor, hopperColor, chests, barrels, shulkers, hoppers, other, panel);
    }
    @Override public void onEnable() {
        clear();
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this);
        clear();
    }
    private void clear() { world = null; scanOrigin = null; pending.clear(); markers = List.of(); cooldown = 0; }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null) { clear(); return; }
        if (world != MC.level) { clear(); world = MC.level; }
        if (scanOrigin != null && scanOrigin.distSqr(MC.player.blockPosition()) > 256) {
            scanOrigin = null; pending.clear(); markers = List.of(); cooldown = 0;
        }
        if (scanOrigin == null) {
            if (cooldown-- > 0) return;
            scanOrigin = MC.player.blockPosition(); chunkRadius = (int) Math.ceil(range.getValue() / 16.0);
            scanIndex = 0; pending.clear();
        }
        int diameter = chunkRadius * 2 + 1;
        int cx = (scanOrigin.getX() >> 4) + (scanIndex % diameter) - chunkRadius;
        int cz = (scanOrigin.getZ() >> 4) + (scanIndex / diameter) - chunkRadius;
        LevelChunk chunk = MC.level.getChunkSource().getChunkNow(cx, cz);
        if (chunk != null) for (BlockEntity block : chunk.getBlockEntities().values()) {
            if (pending.size() >= MAX_MARKERS) break;
            BlockPos pos = block.getBlockPos();
            if (scanOrigin.distSqr(pos) > range.getValueSqr()) continue;
            if (block instanceof HopperBlockEntity || block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity
                    || block instanceof EnderChestBlockEntity || block instanceof ShulkerBoxBlockEntity
                    || block instanceof DispenserBlockEntity)
                pending.add(new Marker(pos.immutable(), block instanceof HopperBlockEntity));
        }
        if (++scanIndex >= diameter * diameter) {
            markers = List.copyOf(pending); scanOrigin = null; cooldown = 40;
        }
    }
    private boolean show(BlockEntity block) {
        if (block instanceof HopperBlockEntity) return hoppers.getValue();
        if (block instanceof ChestBlockEntity || block instanceof EnderChestBlockEntity) return chests.getValue();
        if (block instanceof BarrelBlockEntity) return barrels.getValue();
        if (block instanceof ShulkerBoxBlockEntity) return shulkers.getValue();
        return block instanceof DispenserBlockEntity && other.getValue();
    }
    private boolean valid(Marker marker) {
        if (MC.player.position().distanceToSqr(Vec3.atCenterOf(marker.pos())) > range.getValueSqr()
                || !MC.level.hasChunkAt(marker.pos())) return false;
        BlockEntity entity = MC.level.getBlockEntity(marker.pos());
        return entity != null && show(entity) && (entity instanceof HopperBlockEntity) == marker.hopper();
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null || world != MC.level) return;
        for (Marker marker : markers) if (valid(marker))
            event.getRenderer().drawBox(new AABB(marker.pos()), marker.hopper() ? hopperColor.getValue() : containerColor.getValue(), 1.5f);
    }
    @Override public void onRender(Render2DEvent event) {
        if (!panel.getValue() || MC.player == null || MC.level == null || world != MC.level) return;
        int containers = 0, hopperCount = 0;
        for (Marker marker : markers) if (valid(marker)) { if (marker.hopper()) hopperCount++; else containers++; }
        String text = "Base ESP  |  Containers: " + containers + "  Hoppers: " + hopperCount + (markers.size() >= MAX_MARKERS ? " (capped)" : "");
        event.getRenderer().drawString(text, 8, 100, GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
    }
}
