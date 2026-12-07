/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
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
import net.aoba.module.modules.render.base.BaseEvidence;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.ShaderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

/** Incremental scan of a local vertical slice of loaded chunks. */
public final class BaseFinder extends Module implements TickListener, Render2DListener, Render3DListener {
    private static final int PER_TICK = 2500, HEIGHT = 33;
    private static final Set<String> STORAGE = Set.of("chest", "trapped_chest", "ender_chest", "barrel", "hopper", "shulker_box");
    private static final Set<String> REDSTONE = Set.of("redstone_wire", "redstone_torch", "redstone_wall_torch", "repeater", "comparator", "redstone_lamp", "observer", "piston", "sticky_piston", "dispenser", "dropper");
    private static final Set<String> GROWTH = Set.of("amethyst_cluster", "large_amethyst_bud", "medium_amethyst_bud", "small_amethyst_bud", "pointed_dripstone", "kelp", "kelp_plant", "grass_block", "cactus", "sugar_cane", "bamboo");
    private final FloatSetting radius = FloatSetting.builder().id("basefinder_radius").displayName("Chunk radius").description("Loaded chunks around you; scans 16 blocks above and below.").defaultValue(2f).minValue(1f).maxValue(4f).step(1f).build();
    private final FloatSetting threshold = FloatSetting.builder().id("basefinder_threshold").displayName("Minimum score").description("Heuristic score, not a probability.").defaultValue(20f).minValue(1f).maxValue(100f).step(1f).build();
    private final BooleanSetting storage = flag("storage", "Storage");
    private final BooleanSetting redstone = flag("redstone", "Redstone and machinery");
    private final BooleanSetting crafted = flag("crafted", "Crafted blocks");
    private final BooleanSetting obsidian = flag("obsidian", "Obsidian concentrations");
    private final BooleanSetting growth = flag("growth", "Natural growth context");
    private final BooleanSetting panel = flag("panel", "Chunk list");
    private final ShaderSetting color = ShaderSetting.builder().id("basefinder_color").displayName("Marker color").description("Suspicious chunk marker color.").defaultValue(Shader.solid(new Color(255, 180, 70, 180))).build();
    private record Marker(int x, int z, int y, int score, List<String> reasons) { }
    private final List<Marker> pending = new ArrayList<>();
    private List<Marker> results = List.of();
    private Object world;
    private BlockPos origin;
    private int r, chunkIndex, cursor, cooldown, stores, circuits, builds, obsidianCount, plants;
    private int evidenceMask = -1;
    private static BooleanSetting flag(String id, String name) {
        return BooleanSetting.builder().id("basefinder_" + id).displayName(name).description(name).defaultValue(true).build();
    }
    public BaseFinder() {
        super("BaseFinder"); setCategory(Category.of("Render"));
        setDescription("Scores evidence in nearby loaded chunks; not a probability.");
        addSettings(radius, threshold, storage, redstone, crafted, obsidian, growth, panel, color);
    }
    @Override public void onEnable() {
        reset(); Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this); reset();
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    private void reset() { world = null; origin = null; pending.clear(); results = List.of(); cooldown = 0; evidenceMask = -1; }
    private void clearCounts() { stores = circuits = builds = obsidianCount = plants = 0; }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null) { reset(); return; }
        if (world != MC.level) { reset(); world = MC.level; }
        int mask = (storage.getValue() ? 1 : 0) | (redstone.getValue() ? 2 : 0)
                | (crafted.getValue() ? 4 : 0) | (obsidian.getValue() ? 8 : 0) | (growth.getValue() ? 16 : 0);
        if (mask != evidenceMask) {
            origin = null; pending.clear(); results = List.of(); cooldown = 0; evidenceMask = mask;
        }
        if (origin != null && (origin.distSqr(MC.player.blockPosition()) > 256 || r != radius.getValue().intValue())) {
            origin = null; pending.clear(); results = List.of(); cooldown = 0;
        }
        if (origin == null) {
            if (cooldown-- > 0) return;
            origin = MC.player.blockPosition(); r = radius.getValue().intValue(); chunkIndex = cursor = 0;
            pending.clear(); clearCounts();
        }
        int diameter = r * 2 + 1;
        int cx = (origin.getX() >> 4) + chunkIndex % diameter - r;
        int cz = (origin.getZ() >> 4) + chunkIndex / diameter - r;
        if (MC.level.getChunkSource().getChunkNow(cx, cz) == null) { nextChunk(diameter, cx, cz, false); return; }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int limit = Math.min(16 * 16 * HEIGHT, cursor + PER_TICK);
        while (cursor < limit) {
            int i = cursor++;
            pos.set((cx << 4) + i % 16, origin.getY() - 16 + i / 256, (cz << 4) + (i / 16) % 16);
            Block block = MC.level.getBlockState(pos).getBlock();
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (STORAGE.contains(id) || id.endsWith("_shulker_box")) stores++;
            else if (REDSTONE.contains(id)) circuits++;
            else if (id.equals("obsidian")) obsidianCount++;
            else if (id.equals("deepslate_bricks") || id.equals("deepslate_tiles") || id.equals("polished_deepslate")
                    || id.equals("chiseled_deepslate") || id.equals("cracked_deepslate_bricks") || id.equals("cracked_deepslate_tiles")) builds++;
            else if (GROWTH.contains(id)) plants++;
        }
        if (cursor >= 16 * 16 * HEIGHT) nextChunk(diameter, cx, cz, true);
    }
    private void nextChunk(int diameter, int cx, int cz, boolean loaded) {
        if (loaded) {
            BaseEvidence.Result result = BaseEvidence.score(new BaseEvidence.Counts(storage.getValue() ? stores : 0,
                    redstone.getValue() ? circuits : 0, crafted.getValue() ? builds : 0,
                    obsidian.getValue() ? obsidianCount : 0, growth.getValue() ? plants : 0));
            if (result.score() > 0) pending.add(new Marker(cx, cz, origin.getY(), result.score(), result.reasons()));
        }
        cursor = 0; clearCounts();
        if (++chunkIndex >= diameter * diameter) {
            pending.sort(Comparator.comparingInt(Marker::score).reversed());
            results = List.copyOf(pending); origin = null; cooldown = 40;
        }
    }
    private boolean visible(Marker m) {
        return m.score() >= threshold.getValue() && MC.level.getChunkSource().getChunkNow(m.x(), m.z()) != null
                && Math.abs((MC.player.blockPosition().getX() >> 4) - m.x()) <= radius.getValue()
                && Math.abs((MC.player.blockPosition().getZ() >> 4) - m.z()) <= radius.getValue();
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null || world != MC.level) return;
        for (Marker m : results) if (visible(m)) {
            int x = m.x() << 4, z = m.z() << 4;
            event.getRenderer().drawBox(new AABB(x, m.y() - 16, z, x + 16, m.y() + 17, z + 16), color.getValue(), 1.5f);
        }
    }
    @Override public void onRender(Render2DEvent event) {
        if (!panel.getValue() || MC.player == null || MC.level == null || world != MC.level) return;
        int line = 0;
        for (Marker m : results) {
            if (!visible(m)) continue;
            String text = "Chunk " + m.x() + "," + m.z() + " score " + m.score() + ": " + String.join(", ", m.reasons());
            event.getRenderer().drawString(text, 8, 165 + line * 16, GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
            if (++line == 5) break;
        }
    }
}
