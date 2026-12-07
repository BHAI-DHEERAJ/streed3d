/* CypherV6, based on Aoba Client. GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.ArrayList;
import java.util.List;
import net.aoba.Aoba;
import net.aoba.event.events.Render3DEvent;
import net.aoba.event.events.TickEvent.Pre;
import net.aoba.event.events.TickEvent.Post;
import net.aoba.event.listeners.Render3DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.colors.Color;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;

/** Highlights nearby crop blocks. The bounded scan runs only once per second. */
public class FarmESP extends Module implements TickListener, Render3DListener {
    private final FloatSetting radius = FloatSetting.builder().id("farmesp_radius").displayName("Radius")
            .description("Horizontal crop search radius.").defaultValue(12f).minValue(2f).maxValue(24f).step(1f).build();
    private final List<BlockPos> crops = new ArrayList<>();
    private int ticks;
    public FarmESP() {
        super("FarmESP");
        setCategory(Category.of("Render"));
        setDescription("Highlights nearby planted crops.");
        addSetting(radius);
    }
    @Override public void onEnable() {
        ticks = 20;
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render3DListener.class, this);
    }
    @Override public void onDisable() {
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render3DListener.class, this);
        crops.clear();
    }
    @Override public void onToggle() { }
    @Override public void onTick(Post event) { }
    @Override public void onTick(Pre event) {
        if (MC.player == null || MC.level == null) { crops.clear(); return; }
        if (++ticks < 20) return;
        ticks = 0;
        crops.clear();
        BlockPos origin = MC.player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r = radius.getValue().intValue();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int y = -3; y <= 3; y++) {
                    pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    if (MC.level.hasChunkAt(pos) && MC.level.getBlockState(pos).getBlock() instanceof CropBlock)
                        crops.add(pos.immutable());
                }
    }
    @Override public void onRender(Render3DEvent event) {
        if (MC.level == null || MC.player == null) return;
        Shader color = Shader.solid(new Color(0f, 1f, 0.4f, 0.3f));
        for (BlockPos pos : crops) event.getRenderer().drawBox(new AABB(pos), color, 1.5f);
    }
}
