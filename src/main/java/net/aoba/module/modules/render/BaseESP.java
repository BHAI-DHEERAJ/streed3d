/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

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
import net.aoba.module.modules.render.storage.LoadedStorageScan;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.ShaderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.AABB;

/** Independent container overview using only already loaded block entities. */
public final class BaseESP extends Module implements TickListener, Render3DListener, Render2DListener {
    private static final int MAX_MARKERS = 8192;
    private final LoadedStorageScan scan = new LoadedStorageScan();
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
    private static BooleanSetting flag(String id, String name) {
        return BooleanSetting.builder().id(id).displayName(name).description("Show " + name.toLowerCase(java.util.Locale.ROOT) + ".").defaultValue(true).build();
    }
    public BaseESP() {
        super("BaseESP"); setCategory(Category.of("Render"));
        setDescription("Counts and highlights loaded containers and hoppers within render distance.");
        addSettings(containerColor, hopperColor, chests, barrels, shulkers, hoppers, other, panel);
    }
    @Override public void onEnable() {
        scan.clear(); Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this); scan.clear();
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.player == null || MC.level == null) { scan.clear(); return; }
        scan.tick(MC.level, MC.player.blockPosition(), MC.options.getEffectiveRenderDistance());
    }
    private boolean show(BlockEntity block) {
        if (block instanceof HopperBlockEntity) return hoppers.getValue();
        if (block instanceof ChestBlockEntity || block instanceof EnderChestBlockEntity) return chests.getValue();
        if (block instanceof BarrelBlockEntity) return barrels.getValue();
        if (block instanceof ShulkerBoxBlockEntity) return shulkers.getValue();
        return block instanceof DispenserBlockEntity && other.getValue();
    }
    private BlockEntity valid(BlockPos pos) {
        if (!scan.includes(pos) || !MC.level.hasChunkAt(pos)) return null;
        BlockEntity entity = MC.level.getBlockEntity(pos);
        return entity != null && show(entity) ? entity : null;
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.player == null || MC.level == null || !scan.matchesWorld(MC.level)) return;
        int drawn = 0;
        for (var positions : scan.chunks()) for (BlockPos pos : positions) {
            BlockEntity entity = valid(pos);
            if (entity == null) continue;
            event.getRenderer().drawBox(new AABB(pos), entity instanceof HopperBlockEntity ? hopperColor.getValue() : containerColor.getValue(), 1.5f);
            if (++drawn >= MAX_MARKERS) return;
        }
    }
    @Override public void onRender(Render2DEvent event) {
        if (!panel.getValue() || MC.player == null || MC.level == null || !scan.matchesWorld(MC.level)) return;
        int containers = 0, hopperCount = 0;
        for (var positions : scan.chunks()) for (BlockPos pos : positions) {
            BlockEntity entity = valid(pos);
            if (entity instanceof HopperBlockEntity) hopperCount++;
            else if (entity != null) containers++;
        }
        String text = "Base ESP  |  Containers: " + containers + "  Hoppers: " + hopperCount + (containers + hopperCount > MAX_MARKERS ? " (render capped)" : "");
        event.getRenderer().drawString(text, 8, 100, GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
    }
}
