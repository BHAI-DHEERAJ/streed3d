/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.List;
import net.aoba.Aoba;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.ColorSetting;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Incremental loaded-block scan. The two trapped-chest options refer to one block. */
public final class BlockESP extends Module implements TickListener, Render3DListener {
    private static final int BUDGET = 4000, MAX_MARKERS = 2048, HALF_HEIGHT = 16;
    private static final String[][] TYPES = {
        {"Redstone dust","redstone_wire","DC143C"}, {"Redstone torch","redstone_torch|redstone_wall_torch","FFBF00"},
        {"Redstone block","redstone_block","FF2400"}, {"Repeater","repeater","FFD700"}, {"Comparator","comparator","32CD32"},
        {"Observer","observer","4169E1"}, {"Piston","piston","8B4513"}, {"Sticky piston","sticky_piston","50C878"},
        {"Slime block","slime_block","7FFF00"}, {"Honey block","honey_block","E5A100"}, {"Target block","target","FF69B4"},
        {"Lever","lever","36454F"}, {"Buttons","#button","C0C0C0"}, {"Stone pressure plate","stone_pressure_plate|polished_blackstone_pressure_plate","708090"},
        {"Wood pressure plates","#wood_plate","CD853F"}, {"Weighted pressure plates","light_weighted_pressure_plate|heavy_weighted_pressure_plate","FF7F50"},
        {"Tripwire hook","tripwire_hook","EE82EE"}, {"Tripwire","tripwire","FF66AA"}, {"Trapped chest redstone","trapped_chest","40E0D0"},
        {"Daylight detector","daylight_detector","D4AF37"}, {"Lightning rod","lightning_rod","4B0082"}, {"Redstone lamp","redstone_lamp","FFFDD0"},
        {"Note block","note_block","FF00FF"}, {"Sculk sensor","sculk_sensor","00FFFF"}, {"Calibrated sculk sensor","calibrated_sculk_sensor","7FFFD4"},
        {"Crafter","crafter","F28500"}, {"Chest","chest","D2691E"}, {"Trapped chest storage","trapped_chest","E0115F"},
        {"Barrel","barrel","CD7F32"}, {"Ender chest","ender_chest","9966CC"}, {"Shulker boxes","#shulker","FF00FF"},
        {"Hopper","hopper","2A3439"}, {"Hopper minecart","@hopper_minecart","0047AB"}, {"Chest minecart","@chest_minecart","F4C430"},
        {"Furnace minecart","@furnace_minecart","800020"}, {"Dropper","dropper","8A9A5B"}, {"Dispenser","dispenser","007FFF"},
        {"Item frame","@item_frame","C04000"}, {"Glow item frame","@glow_item_frame","F7E7CE"}, {"Chiseled bookshelf","chiseled_bookshelf","8E4585"}
    };
    private static final String[][] NAMES = new String[TYPES.length][];
    static { for (int i = 0; i < TYPES.length; i++) NAMES[i] = TYPES[i][1].split("\\|"); }
    private final BooleanSetting[] enabled = new BooleanSetting[TYPES.length];
    private final Shader[] fills = new Shader[TYPES.length], outlines = new Shader[TYPES.length];
    private int paletteKey = Integer.MIN_VALUE;
    private final BooleanSetting tracers = bool("tracers", "Tracers", false);
    private final BooleanSetting custom = bool("custom_color", "Use custom color", false);
    private final ColorSetting color = ColorSetting.builder().id("blockesp_custom_color_value").displayName("Custom color")
            .description("Used when custom color is enabled.").defaultValue(new Color(255,255,255)).build();
    private final FloatSetting fill = number("fill_opacity", "Fill opacity", 0.15f, 0, 1, 0.05f);
    private final FloatSetting stroke = number("stroke_opacity", "Stroke opacity", 0.9f, 0, 1, 0.05f);
    private final FloatSetting thickness = number("stroke_width", "Stroke width", 1.5f, 0.5f, 5, 0.5f);
    private final FloatSetting radius = number("scan_radius", "Scan radius", 24, 8, 48, 1);
    private record Marker(BlockPos pos, int kind) { }
    private final List<Marker> found = new ArrayList<>();
    private List<Marker> displayed = List.of();
    private Object world;
    private BlockPos origin;
    private int cursor, scanRadius, cooldown;
    private static BooleanSetting bool(String id, String name, boolean value) {
        return BooleanSetting.builder().id("blockesp_v2_" + id).displayName(name).description(name).defaultValue(value).build();
    }
    private static FloatSetting number(String id, String name, float def, float min, float max, float step) {
        return FloatSetting.builder().id("blockesp_v2_" + id).displayName(name).description(name).defaultValue(def).minValue(min).maxValue(max).step(step).build();
    }
    public BlockESP() {
        super("BlockESP"); setCategory(Category.of("Render"));
        setDescription("Highlights selected redstone and storage types in loaded nearby blocks.");
        addSettings(tracers, custom, color, fill, stroke, thickness, radius);
        for (int i=0;i<TYPES.length;i++) { enabled[i] = bool("type_" + i, TYPES[i][0], true); addSetting(enabled[i]); }
    }
    private void clear() { world = null; origin = null; found.clear(); displayed = List.of(); cursor = cooldown = 0; }
    @Override public void onEnable() { clear(); Aoba.getInstance().eventManager.AddListener(TickListener.class,this); Aoba.getInstance().eventManager.AddListener(Render3DListener.class,this); }
    @Override public void onDisable() { Aoba.getInstance().eventManager.RemoveListener(TickListener.class,this); Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class,this); clear(); }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    private int kind(String id, boolean entity) {
        for (int i=0;i<TYPES.length;i++) {
            if (!enabled[i].getValue()) continue;
            String pattern = TYPES[i][1];
            if (entity) { if (pattern.equals("@" + id)) return i; continue; }
            if (pattern.startsWith("@")) continue;
            if (pattern.equals("#button") && id.endsWith("_button")) return i;
            if (pattern.equals("#wood_plate") && id.endsWith("_pressure_plate") && !id.contains("stone") && !id.contains("weighted")) return i;
            if (pattern.equals("#shulker") && (id.equals("shulker_box") || id.endsWith("_shulker_box"))) return i;
            for (String name : NAMES[i]) if (name.equals(id)) return i;
        }
        return -1;
    }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.level == null || MC.player == null) { clear(); return; }
        if (world != MC.level) { clear(); world = MC.level; }
        int r = radius.getValue().intValue();
        if (origin != null && (origin.distSqr(MC.player.blockPosition()) > 64 || scanRadius != r)) { origin = null; displayed = List.of(); }
        if (origin == null) {
            if (cooldown-- > 0) return;
            origin = MC.player.blockPosition(); scanRadius = r; cursor = 0; found.clear();
        }
        int width = 2*r+1, total = width*width*(2*HALF_HEIGHT+1), end = Math.min(total, cursor+BUDGET);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (cursor < end) {
            int n = cursor++;
            p.set(origin.getX() + n % width - r, origin.getY() + n / (width*width) - HALF_HEIGHT, origin.getZ() + (n / width) % width - r);
            if (!MC.level.hasChunkAt(p) || p.getY() < MC.level.getMinY() || p.getY() > MC.level.getMaxY()) continue;
            var state = MC.level.getBlockState(p);
            if (state.isAir()) continue;
            int type = kind(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), false);
            if (type >= 0 && found.size() < MAX_MARKERS) found.add(new Marker(p.immutable(), type));
        }
        if (cursor >= total) { displayed = List.copyOf(found); origin = null; cooldown = 10; }
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.level == null || MC.player == null || world != MC.level) return;
        int key = java.util.Objects.hash(custom.getValue(), color.getValue(), fill.getValue(), stroke.getValue());
        if (key != paletteKey) {
        paletteKey = key;
        for (int i=0;i<TYPES.length;i++) {
            int rgb = Integer.parseInt(TYPES[i][2],16);
            Color c = custom.getValue() ? color.getValue() : new Color((rgb>>16)&255,(rgb>>8)&255,rgb&255);
            fills[i] = Shader.solid(c.withAlpha(Math.round(fill.getValue()*255)));
            outlines[i] = Shader.solid(c.withAlpha(Math.round(stroke.getValue()*255)));
        }
        }
        Vec3 eye = MC.player.getEyePosition();
        // Renderer3D starts a batch whenever the shader changes. Group by type and
        // draw all fills then outlines to avoid thousands of tiny GPU batches.
        List<List<AABB>> groups = new ArrayList<>(TYPES.length);
        for (int i = 0; i < TYPES.length; i++) groups.add(new ArrayList<>());
        int count = 0;
        for (Marker marker : displayed) {
            BlockPos p = marker.pos();
            if (!MC.level.hasChunkAt(p) || eye.distanceToSqr(Vec3.atCenterOf(p)) > (radius.getValue()+3)*(radius.getValue()+3)) continue;
            int type = kind(BuiltInRegistries.BLOCK.getKey(MC.level.getBlockState(p).getBlock()).getPath(), false);
            if (type >= 0) { groups.get(type).add(new AABB(p)); count++; }
        }
        for (Entity entity : Aoba.getInstance().entityManager.getEntities()) {
            if (count >= MAX_MARKERS) break;
            if (entity.isRemoved() || entity.position().distanceToSqr(eye) > radius.getValueSqr()) continue;
            int type = kind(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(), true);
            if (type >= 0) { groups.get(type).add(entity.getBoundingBox()); count++; }
        }
        for (int type = 0; type < TYPES.length; type++) {
            List<AABB> boxes = groups.get(type);
            if (boxes.isEmpty()) continue;
            if (fill.getValue() > 0)
                for (AABB box : boxes) event.getRenderer().drawBox(box, fills[type], 0);
            if (stroke.getValue() > 0) {
                for (AABB box : boxes) {
                    event.getRenderer().drawBoxOutline(box, outlines[type], thickness.getValue());
                    if (tracers.getValue()) event.getRenderer().drawLine(eye, box.getCenter(), outlines[type], thickness.getValue());
                }
            }
        }
    }
}
