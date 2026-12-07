/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Marks only ancient debris actually present in loaded client-side blocks. */
public final class AncientDebrisFinder extends Module implements TickListener, Render3DListener, Render2DListener {
    private static final int BLOCKS_PER_TICK = 2500, MAX_RESULTS = 256;
    private final FloatSetting range = FloatSetting.builder().id("debrisfinder_range").displayName("Range")
            .description("Horizontal scan range; vertical range is limited to 16 blocks.").defaultValue(24f).minValue(8f).maxValue(48f).step(2f).build();
    private final ShaderSetting color = ShaderSetting.builder().id("debrisfinder_color").displayName("Color")
            .description("Verified ancient debris marker color.").defaultValue(Shader.solid(new Color(255, 155, 65, 200))).build();
    private final BooleanSetting panel = BooleanSetting.builder().id("debrisfinder_panel").displayName("Nearby list")
            .description("Show verified locations and distances.").defaultValue(true).build();
    private final List<BlockPos> pending = new ArrayList<>();
    private List<BlockPos> results = List.of();
    private Object world;
    private BlockPos origin;
    private int radius, cursor, cooldown;
    public AncientDebrisFinder() {
        super("AncientDebrisFinder"); setCategory(Category.of("Render"));
        setDescription("Marks verified ancient debris in loaded Nether blocks."); addSettings(range, color, panel);
    }
    @Override public void onEnable() {
        clear(); Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this); clear();
    }
    private void clear() { world = null; origin = null; pending.clear(); results = List.of(); cooldown = 0; }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null || !MC.level.dimension().equals(Level.NETHER)) { clear(); return; }
        if (world != MC.level) { clear(); world = MC.level; }
        if (origin != null && (origin.distSqr(MC.player.blockPosition()) > 64 || radius != range.getValue().intValue())) {
            origin = null; pending.clear(); results = List.of(); cooldown = 0;
        }
        if (origin == null) {
            if (cooldown-- > 0) return;
            origin = MC.player.blockPosition(); radius = range.getValue().intValue(); cursor = 0; pending.clear();
        }
        int width = radius * 2 + 1, vertical = Math.min(radius, 16), total = width * width * (vertical * 2 + 1);
        int limit = Math.min(total, cursor + BLOCKS_PER_TICK);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (cursor < limit) {
            int i = cursor++;
            pos.set(origin.getX() + i % width - radius, origin.getY() + i / (width * width) - vertical,
                    origin.getZ() + (i / width) % width - radius);
            if (pending.size() < MAX_RESULTS && MC.level.hasChunkAt(pos) && MC.level.getBlockState(pos).is(Blocks.ANCIENT_DEBRIS))
                pending.add(pos.immutable());
        }
        if (cursor >= total) {
            pending.sort(Comparator.comparingDouble(origin::distSqr));
            results = List.copyOf(pending); origin = null; cooldown = 30;
        }
    }
    private boolean valid(BlockPos pos) {
        return MC.level.hasChunkAt(pos) && MC.level.getBlockState(pos).is(Blocks.ANCIENT_DEBRIS)
                && MC.player.position().distanceToSqr(Vec3.atCenterOf(pos)) <= range.getValueSqr();
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null || world != MC.level) return;
        for (BlockPos pos : results) if (valid(pos)) event.getRenderer().drawBox(new AABB(pos), color.getValue(), 2f);
    }
    @Override public void onRender(Render2DEvent event) {
        if (!panel.getValue() || MC.player == null || MC.level == null || world != MC.level) return;
        int line = 0;
        for (BlockPos pos : results) {
            if (line >= 5) break;
            if (!valid(pos)) continue;
            double distance = MC.player.position().distanceTo(Vec3.atCenterOf(pos));
            String text = String.format(java.util.Locale.ROOT, "Debris (verified): %d %d %d  %.0fm", pos.getX(), pos.getY(), pos.getZ(), distance);
            event.getRenderer().drawString(text, 8, 130 + line * 16, GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
            line++;
        }
    }
}
