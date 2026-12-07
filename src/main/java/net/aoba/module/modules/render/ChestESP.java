/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import net.aoba.Aoba;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.render.storage.LoadedStorageScan;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.EnumSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.ShaderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** StorageESP and ChestESP are the same module; only boxes/tracers are drawn, never text. */
public class ChestESP extends Module implements Render3DListener, TickListener {
    private static final int MAX_RENDER = 8192;
    private final LoadedStorageScan scan = new LoadedStorageScan();
    private final ShaderSetting color = ShaderSetting.builder().id("chestesp_color").displayName("Color")
            .description("Color").defaultValue(Shader.solid(new Color(0, 1f, 1f, 0.3f))).build();
    private final FloatSetting lineThickness = FloatSetting.builder().id("chestesp_linethickness")
            .displayName("Line Thickness").description("Adjust the thickness of the ESP box lines").defaultValue(2f)
            .minValue(0f).maxValue(5f).step(0.1f).build();
    private final EnumSetting<EspDrawMode> mode = EnumSetting.<EspDrawMode>builder().id("storageesp_mode")
            .displayName("Draw Mode").description("Boxes, tracers, or both.").defaultValue(EspDrawMode.Boxes).build();
    private final BooleanSetting chests = setting("storageesp_chests", "Chests");
    private final BooleanSetting barrels = setting("storageesp_barrels", "Barrels");
    private final BooleanSetting shulkers = setting("storageesp_shulkers", "Shulker boxes");
    private final BooleanSetting hoppers = setting("storageesp_hoppers", "Hoppers");
    private final BooleanSetting dispensers = setting("storageesp_dispensers", "Dispensers and droppers");
    private static BooleanSetting setting(String id, String name) {
        return BooleanSetting.builder().id(id).displayName(name).description("Highlight " + name + ".").defaultValue(true).build();
    }
    private boolean included(BlockEntity block) {
        if (block instanceof HopperBlockEntity) return hoppers.getValue();
        if (block instanceof ChestBlockEntity || block instanceof EnderChestBlockEntity) return chests.getValue();
        if (block instanceof BarrelBlockEntity) return barrels.getValue();
        if (block instanceof ShulkerBoxBlockEntity) return shulkers.getValue();
        return block instanceof DispenserBlockEntity && dispensers.getValue();
    }
    public ChestESP() {
        super("StorageESP"); setCategory(Category.of("Render"));
        setDescription("Highlights loaded storage within render distance without text.");
        addSettings(color, lineThickness, mode, chests, barrels, shulkers, hoppers, dispensers);
    }
    @Override public void onEnable() {
        scan.clear(); Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this); scan.clear();
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null) { scan.clear(); return; }
        scan.tick(MC.level, MC.player.blockPosition(), MC.options.getEffectiveRenderDistance());
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null || !scan.matchesWorld(MC.level)) return;
        Entity camera = MC.getCameraEntity() == null ? MC.player : MC.getCameraEntity();
        Vec3 start = camera.getEyePosition().add(camera.getViewVector(1f));
        int drawn = 0;
        for (var positions : scan.chunks()) for (BlockPos pos : positions) {
            if (!scan.includes(pos) || !MC.level.hasChunkAt(pos)) continue;
            BlockEntity entity = MC.level.getBlockEntity(pos);
            if (entity == null || !included(entity)) continue;
            AABB box = new AABB(pos);
            if (mode.getValue() != EspDrawMode.Tracers) event.getRenderer().drawBox(box, color.getValue(), lineThickness.getValue());
            if (mode.getValue() != EspDrawMode.Boxes) event.getRenderer().drawLine(start, box.getCenter(), color.getValue(), lineThickness.getValue());
            if (++drawn >= MAX_RENDER) return;
        }
    }
}
