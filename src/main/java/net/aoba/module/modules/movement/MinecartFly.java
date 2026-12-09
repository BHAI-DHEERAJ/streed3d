/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.movement;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import com.mojang.blaze3d.platform.InputConstants;
import net.aoba.Aoba;
import net.aoba.event.events.GameLeftEvent;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.GameLeftListener;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.GuiManager;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.movement.boatfly.BoatFlightMath;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Vanilla minecarts are server-authoritative; only the integrated server is supported. */
public final class MinecartFly extends Module implements TickListener, Render2DListener, GameLeftListener {
    private final FloatSetting speed = number("horizontal_speed", "Horizontal speed", 0.35f, 1.5f);
    private final FloatSetting vertical = number("vertical_speed", "Vertical speed", 0.2f, 1f);
    private final AtomicBoolean pending = new AtomicBoolean();
    private volatile long generation;
    private String status = "Single-player only";
    private static FloatSetting number(String id, String name, float initial, float max) {
        return FloatSetting.builder().id("minecartfly_" + id).displayName(name).description("Blocks per tick.")
                .defaultValue(initial).minValue(0.05f).maxValue(max).step(0.05f).build();
    }
    public MinecartFly() {
        super("MinecartFly"); setCategory(Category.of("Movement"));
        setDescription("Fly your minecart in single-player using W/A/S/D and up/down arrows.");
        addSettings(speed, vertical);
    }
    @Override public void onEnable() {
        generation++; status = "Single-player only";
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class, this);
        Aoba.getInstance().eventManager.AddListener(GameLeftListener.class, this);
    }
    @Override public void onDisable() {
        generation++;
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(GameLeftListener.class, this);
    }
    @Override public void onToggle() { }
    @Override public void onGameLeft(GameLeftEvent event) { generation++; status = "World left"; }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onTick(TickEvent.Pre event) {
        MinecraftServer server = MC.getSingleplayerServer();
        if (server == null) { generation++; status = "Single-player only"; return; }
        if (MC.player == null || MC.level == null || !MC.player.isAlive()
                || !(MC.player.getVehicle() instanceof Minecart cart) || cart.getFirstPassenger() != MC.player) {
            generation++; status = "Enter a rideable minecart"; return;
        }
        if (MC.gui.screen() != null || MC.gui.overlay() != null || !MC.isWindowActive() || !MC.mouseHandler.isMouseGrabbed()
                || Aoba.getInstance().guiManager.isClickGuiOpen()
                || Aoba.getInstance().moduleManager.freecam.state.getValue()
                || Aoba.getInstance().moduleManager.copyME.state.getValue()) {
            generation++; status = "Paused"; return;
        }
        var m = BoatFlightMath.motion(MC.player.getYRot(),
                InputConstants.isKeyDown(InputConstants.KEY_W), InputConstants.isKeyDown(InputConstants.KEY_S),
                InputConstants.isKeyDown(InputConstants.KEY_A), InputConstants.isKeyDown(InputConstants.KEY_D),
                InputConstants.isKeyDown(InputConstants.KEY_UP), InputConstants.isKeyDown(InputConstants.KEY_DOWN),
                speed.getValue(), vertical.getValue());
        Vec3 motion = new Vec3(m.x(), m.y(), m.z());
        UUID playerId = MC.player.getUUID(), cartId = cart.getUUID();
        var dimension = MC.level.dimension();
        long expectedGeneration = generation;
        if (!pending.compareAndSet(false, true)) { status = "Waiting for server"; return; }
        status = "Flying (single-player)";
        try {
            server.execute(() -> {
                try {
                    if (generation != expectedGeneration) return;
                    ServerPlayer player = server.getPlayerList().getPlayer(playerId);
                    if (player == null || !player.isAlive() || player.isSpectator() || !player.level().dimension().equals(dimension)
                            || !(player.getVehicle() instanceof Minecart minecart) || !minecart.getUUID().equals(cartId)
                            || minecart.getFirstPassenger() != player || minecart.isRemoved()) return;
                    AABB next = minecart.getBoundingBox().move(motion);
                    int y = (int)Math.floor(next.minY);
                    if (next.minY < player.level().getMinY() || next.maxY > player.level().getMaxY() + 1.0
                            || !player.level().hasChunkAt(BlockPos.containing(next.minX, y, next.minZ))
                            || !player.level().hasChunkAt(BlockPos.containing(next.maxX, y, next.minZ))
                            || !player.level().hasChunkAt(BlockPos.containing(next.minX, y, next.maxZ))
                            || !player.level().hasChunkAt(BlockPos.containing(next.maxX, y, next.maxZ))) return;
                    // This runs on the integrated server thread. The normal entity move
                    // performs collision checks and the server broadcasts its position.
                    minecart.setDeltaMovement(Vec3.ZERO);
                    minecart.move(MoverType.SELF, motion);
                } finally { pending.set(false); }
            });
        } catch (RuntimeException e) { pending.set(false); throw e; }
    }
    @Override public void onRender(Render2DEvent event) {
        if (MC.player != null && MC.level != null)
            event.getRenderer().drawString("MinecartFly: " + status, 8, 230,
                    GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
    }
}
