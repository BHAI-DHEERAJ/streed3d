/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import net.aoba.Aoba;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.events.TickEvent.Pre;
import net.aoba.event.events.TickEvent.Post;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.GuiManager;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.render.farm.FarmDetection;
import net.aoba.module.modules.render.storage.ChunkRange;
import net.aoba.module.modules.render.farm.FarmDetection.Candidate;
import net.aoba.module.modules.render.farm.FarmDetection.Kind;
import net.aoba.module.modules.render.farm.FarmDetection.Point;
import net.aoba.module.modules.render.farm.FarmDetection.Structure;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.EnumSetting;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Incremental, confidence-based highlighting of nearby farm-like structures. */
public class FarmESP extends Module implements TickListener, Render3DListener, Render2DListener {
    private static final int BLOCKS_PER_TICK = 3000, MAX_CANDIDATES = 1200, MAX_RENDER = 200;
    private static final Set<String> CIRCUITS = Set.of("redstone_wire", "redstone_torch", "redstone_wall_torch", "repeater", "comparator", "redstone_lamp", "target", "sculk_sensor", "calibrated_sculk_sensor", "daylight_detector");
    private static final Set<String> MACHINES = Set.of("observer", "piston", "sticky_piston", "dispenser", "dropper");
    private static final Set<String> STORAGE = Set.of("hopper", "chest", "trapped_chest", "barrel");
    private static final Set<String> RAILS = Set.of("rail", "powered_rail", "detector_rail", "activator_rail");
    private static final Set<String> CONTEXT = Set.of("slime_block", "honey_block", "soul_sand", "magma_block", "tnt", "water", "lava");
    private static final Shader CIRCUIT_COLOR = Shader.solid(new Color(255, 85, 85, 180));
    private static final Shader MACHINE_COLOR = Shader.solid(new Color(255, 171, 62, 180));
    private static final Shader STORAGE_COLOR = Shader.solid(new Color(66, 208, 255, 180));
    private static final Shader CROP_COLOR = Shader.solid(new Color(97, 240, 115, 180));
    private static final Shader CONTEXT_COLOR = Shader.solid(new Color(198, 145, 255, 170));
    private static final Shader TEXT_COLOR = Shader.solid(new Color(255, 255, 255));

    private final FloatSetting threshold = FloatSetting.builder().id("farmesp_confidence").displayName("Confidence")
            .description("Higher scores require stronger evidence of a farm.").defaultValue(8f).minValue(4f).maxValue(30f).step(1f).build();
    private final EnumSetting<EspDrawMode> mode = EnumSetting.<EspDrawMode>builder().id("farmesp_mode").displayName("Draw Mode")
            .description("Boxes, tracers, or both.").defaultValue(EspDrawMode.Boxes).build();
    private final BooleanSetting circuits = toggle("farmesp_circuits", "Redstone", true);
    private final BooleanSetting machines = toggle("farmesp_machines", "Machines", true);
    private final BooleanSetting storage = toggle("farmesp_storage", "Collection", true);
    private final BooleanSetting crops = toggle("farmesp_crops", "Crops", true);
    private final BooleanSetting context = toggle("farmesp_context", "Nearby farm blocks", true);
    private final BooleanSetting minecarts = toggle("farmesp_minecarts", "Nearby minecarts", true);
    private final BooleanSetting throughWalls = toggle("farmesp_through_walls", "Through walls", true);
    private final BooleanSetting labels = toggle("farmesp_labels", "Structure list", true);
    private List<Structure> structures = List.of();
    private List<Candidate> scan = new ArrayList<>();
    private Object scanWorld;
    private BlockPos origin;
    private int scanRadius, cursor, chunkIndex, pause, refresh;
    private boolean dirty;
    private List<ChunkRange.Chunk> scanChunks = List.of();

    private static BooleanSetting toggle(String id, String name, boolean value) {
        return BooleanSetting.builder().id(id).displayName(name).description(name).defaultValue(value).build();
    }
    public FarmESP() {
        super("FarmESP"); setCategory(Category.of("Render"));
        setDescription("Highlights probable farm structures, not isolated terrain.");
        addSettings(threshold, mode, circuits, machines, storage, crops, context, minecarts, throughWalls, labels);
    }
    @Override public void onEnable() {
        reset();
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this);
        reset();
    }
    private void reset() {
        scanWorld = null; origin = null; structures = List.of(); scan.clear(); scanChunks = List.of();
        cursor = chunkIndex = pause = refresh = 0; dirty = false;
    }
    @Override public void onToggle() { }
    @Override public void onTick(Post event) { }
    @Override public void onTick(Pre event) {
        if (MC.player == null || MC.level == null) { reset(); return; }
        if (scanWorld != MC.level) { reset(); scanWorld = MC.level; }
        int distance = MC.options.getEffectiveRenderDistance();
        if (origin != null && (origin.distSqr(MC.player.blockPosition()) > 1024 || scanRadius != distance)) {
            origin = null; scan.clear(); structures = List.of(); pause = 0;
        }
        if (origin == null) {
            if (pause > 0) { pause--; return; }
            origin = MC.player.blockPosition(); scanRadius = distance; cursor = chunkIndex = refresh = 0;
            scan.clear(); dirty = false;
            scanChunks = ChunkRange.nearestFirst(origin.getX() >> 4, origin.getZ() >> 4, scanRadius);
        }
        int remaining = BLOCKS_PER_TICK, skipped = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (remaining > 0 && chunkIndex < scanChunks.size() && scan.size() < MAX_CANDIDATES) {
            ChunkRange.Chunk chunk = scanChunks.get(chunkIndex);
            if (MC.level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null) {
                chunkIndex++; cursor = 0;
                if (++skipped >= 32) break;
                continue;
            }
            int end = Math.min(16 * 16 * 33, cursor + remaining);
            while (cursor < end && scan.size() < MAX_CANDIDATES) {
                int i = cursor++; remaining--;
                pos.set((chunk.x() << 4) + i % 16, origin.getY() - 16 + i / 256,
                        (chunk.z() << 4) + (i / 16) % 16);
                Block block = MC.level.getBlockState(pos).getBlock();
                Kind kind = kindOf(block);
                if (kind != null && kind != Kind.CONTEXT) {
                    scan.add(new Candidate(new Point(pos.getX(), pos.getY(), pos.getZ()), kind, block.getName().getString()));
                    dirty = true;
                }
            }
            if (cursor >= 16 * 16 * 33) { chunkIndex++; cursor = 0; }
        }
        boolean finished = chunkIndex >= scanChunks.size() || scan.size() >= MAX_CANDIDATES;
        if (dirty && (++refresh >= 20 || finished)) {
            structures = addContext(FarmDetection.detect(scan, threshold.getValue().intValue()));
            refresh = 0; dirty = false;
        }
        if (finished) {
            if (scan.isEmpty()) structures = List.of();
            origin = null; scan = new ArrayList<>(); scanChunks = List.of(); pause = 30;
        }
    }
    private boolean withinRenderDistance(BlockPos pos) {
        BlockPos player = MC.player.blockPosition();
        return ChunkRange.contains(player.getX() >> 4, player.getZ() >> 4,
                MC.options.getEffectiveRenderDistance(), pos.getX() >> 4, pos.getZ() >> 4);
    }
    /** Context blocks are considered only immediately beside an already-qualified structure. */
    private List<Structure> addContext(List<Structure> detected) {
        List<Structure> enriched = new ArrayList<>();
        Set<Point> seen = new HashSet<>();
        for (Structure structure : detected) {
            List<Candidate> blocks = new ArrayList<>(structure.blocks());
            structure.blocks().forEach(c -> seen.add(c.point()));
            int extra = 0;
            for (Candidate candidate : structure.blocks()) {
                if (candidate.kind() == Kind.CROP || extra >= 200) continue;
                Point p = candidate.point();
                for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                    if (extra >= 200) continue;
                    Point point = new Point(p.x() + x, p.y() + y, p.z() + z);
                    if (seen.contains(point)) continue;
                    BlockPos pos = new BlockPos(point.x(), point.y(), point.z());
                    if (!MC.level.hasChunkAt(pos)) continue;
                    Block block = MC.level.getBlockState(pos).getBlock();
                    if (kindOf(block) == Kind.CONTEXT) {
                        seen.add(point);
                        blocks.add(new Candidate(point, Kind.CONTEXT, block.getName().getString()));
                        extra++;
                    }
                }
            }
            enriched.add(new Structure(List.copyOf(blocks), structure.score()));
        }
        return List.copyOf(enriched);
    }

    private static Kind kindOf(Block block) {
        String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (CIRCUITS.contains(id)) return Kind.CIRCUIT;
        if (MACHINES.contains(id)) return Kind.MACHINE;
        if (STORAGE.contains(id)) return Kind.COLLECTION;
        if (RAILS.contains(id)) return Kind.RAIL;
        if (block instanceof CropBlock) return Kind.CROP;
        if (CONTEXT.contains(id) || id.endsWith("_trapdoor") || id.endsWith("_fence_gate")) return Kind.CONTEXT;
        return null;
    }
    private boolean enabled(Kind kind) {
        return switch (kind) {
            case CIRCUIT -> circuits.getValue();
            case MACHINE -> machines.getValue();
            case COLLECTION, RAIL -> storage.getValue();
            case CROP -> crops.getValue();
            case CONTEXT -> context.getValue();
        };
    }
    private static Shader color(Kind kind) {
        return switch (kind) {
            case CIRCUIT -> CIRCUIT_COLOR;
            case MACHINE -> MACHINE_COLOR;
            case COLLECTION, RAIL -> STORAGE_COLOR;
            case CROP -> CROP_COLOR;
            case CONTEXT -> CONTEXT_COLOR;
        };
    }
    private boolean canSee(BlockPos pos) {
        if (throughWalls.getValue()) return true;
        Vec3 eye = MC.player.getEyePosition();
        BlockHitResult hit = MC.level.clip(new ClipContext(eye, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null || scanWorld != MC.level) return;
        Entity camera = MC.getCameraEntity() == null ? MC.player : MC.getCameraEntity();
        Vec3 start = camera.getEyePosition().add(camera.getViewVector(1f));
        int drawn = 0;
        for (Structure structure : structures) {
            for (Candidate candidate : structure.blocks()) {
                if (drawn >= MAX_RENDER) return;
                Point p = candidate.point(); BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
                if (!enabled(candidate.kind()) || !withinRenderDistance(pos) || !MC.level.hasChunkAt(pos)) continue;
                if (kindOf(MC.level.getBlockState(pos).getBlock()) != candidate.kind() || !canSee(pos)) continue;
                AABB box = new AABB(pos);
                if (mode.getValue() != EspDrawMode.Tracers) event.getRenderer().drawBox(box, color(candidate.kind()), 1.5f);
                if (mode.getValue() != EspDrawMode.Boxes) event.getRenderer().drawLine(start, box.getCenter(), color(candidate.kind()), 1.5f);
                drawn++;
            }
        }
        if (minecarts.getValue() && storage.getValue()) {
            for (Entity entity : Aoba.getInstance().entityManager.getEntities()) {
                if (drawn >= MAX_RENDER) break;
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
                if (!id.equals("minecart") && !id.equals("hopper_minecart") && !id.equals("chest_minecart")) continue;
                if (entity.isRemoved() || !withinRenderDistance(entity.blockPosition())) continue;
                boolean nearFarm = false;
                for (Structure structure : structures) {
                    for (Candidate candidate : structure.blocks()) {
                        Point p = candidate.point();
                        if (entity.position().distanceToSqr(Vec3.atCenterOf(new BlockPos(p.x(), p.y(), p.z()))) <= 36) {
                            nearFarm = true; break;
                        }
                    }
                    if (nearFarm) break;
                }
                if (!nearFarm || !canSee(entity.blockPosition())) continue;
                if (mode.getValue() != EspDrawMode.Tracers) event.getRenderer().drawBox(entity.getBoundingBox(), STORAGE_COLOR, 1.5f);
                if (mode.getValue() != EspDrawMode.Boxes) event.getRenderer().drawLine(start, entity.getBoundingBox().getCenter(), STORAGE_COLOR, 1.5f);
                drawn++;
            }
        }
    }
    @Override public void onRender(Render2DEvent event) {
        if (!labels.getValue() || MC.player == null || MC.level == null || scanWorld != MC.level) return;
        int line = 0;
        for (Structure structure : structures) {
            if (line >= 6 || structure.blocks().isEmpty()) break;
            Candidate first = null;
            double distance = Double.MAX_VALUE;
            for (Candidate candidate : structure.blocks()) {
                if (!enabled(candidate.kind())) continue;
                Point point = candidate.point();
                BlockPos pos = new BlockPos(point.x(), point.y(), point.z());
                if (!MC.level.hasChunkAt(pos) || kindOf(MC.level.getBlockState(pos).getBlock()) != candidate.kind()) continue;
                double current = MC.player.position().distanceTo(Vec3.atCenterOf(pos));
                if (current < distance && withinRenderDistance(pos) && canSee(pos)) {
                    first = candidate;
                    distance = current;
                }
            }
            if (first == null) continue;
            String text = String.format(java.util.Locale.ROOT, "Farm: %s · %.0fm · score %d", first.name(), distance, structure.score());
            event.getRenderer().drawString(text, 8, 35 + line * 16, TEXT_COLOR, GuiManager.fontSetting.getValue().getRenderer());
            line++;
        }
    }
}
