/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.movement;

import com.mojang.blaze3d.platform.InputConstants;
import net.aoba.Aoba;
import net.aoba.event.events.GameLeftEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.TickListener;
import net.aoba.event.listeners.GameLeftListener;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.module.modules.movement.boatfly.BoatFlightMath;
import net.aoba.settings.types.FloatSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Only controls the local player's boat through its normal collision-aware movement. */
public final class BoatFly extends Module implements GameLeftListener, TickListener {
    private final FloatSetting speed = FloatSetting.builder().id("boatfly_horizontal_speed").displayName("Horizontal speed")
            .description("Blocks per tick while moving horizontally.").defaultValue(0.35f).minValue(0.05f).maxValue(1.5f).step(0.05f).build();
    private final FloatSetting vertical = FloatSetting.builder().id("boatfly_vertical_speed").displayName("Vertical speed")
            .description("Blocks per tick while ascending or descending.").defaultValue(0.2f).minValue(0.05f).maxValue(1f).step(0.05f).build();
    private AbstractBoat controlled;
    public BoatFly() {
        super("BoatFly"); setCategory(Category.of("Movement"));
        setDescription("Fly your boat with W/A/S/D and up/down arrows. Server approval required.");
        addSettings(speed, vertical);
    }
    @Override public void onEnable() {
        controlled = null; Aoba.getInstance().eventManager.AddListener(GameLeftListener.class, this);
        Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
    }
    @Override public void onDisable() {
        release(); Aoba.getInstance().eventManager.RemoveListener(GameLeftListener.class, this);
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
    }
    @Override public void onTick(TickEvent.Pre event) {
        if (controlled != null && (MC.player == null || MC.level == null || controlled.isRemoved()
                || MC.player.getVehicle() != controlled || controlled.getControllingPassenger() != MC.player)) controlled = null;
    }
    @Override public void onTick(TickEvent.Post event) { }
    @Override public void onToggle() { }
    @Override public void onGameLeft(GameLeftEvent event) { release(); }
    private void release() {
        // Never modify a boat after dismounting or a different player's boat.
        if (controlled != null && MC.player != null && MC.player.getVehicle() == controlled && !controlled.isRemoved())
            controlled.setDeltaMovement(Vec3.ZERO);
        controlled = null;
    }
    private boolean loaded(AABB box) {
        int y = (int)Math.floor(box.minY);
        return MC.level.hasChunkAt(BlockPos.containing(box.minX, y, box.minZ))
                && MC.level.hasChunkAt(BlockPos.containing(box.maxX, y, box.minZ))
                && MC.level.hasChunkAt(BlockPos.containing(box.minX, y, box.maxZ))
                && MC.level.hasChunkAt(BlockPos.containing(box.maxX, y, box.maxZ));
    }
    /** Called immediately before vanilla applies boat movement; true suppresses vanilla steering only. */
    public boolean controlBoat(AbstractBoat boat) {
        if (!state.getValue() || MC.player == null || MC.level == null || boat.isRemoved()
                || MC.player.getVehicle() != boat || boat.getControllingPassenger() != MC.player
                || !boat.isLocalInstanceAuthoritative()) return false;
        if (!MC.player.isAlive() || MC.gui.screen() != null || MC.gui.overlay() != null
                || !MC.isWindowActive() || !MC.mouseHandler.isMouseGrabbed()
                || Aoba.getInstance().guiManager.isClickGuiOpen()
                || Aoba.getInstance().moduleManager.freecam.state.getValue()
                || Aoba.getInstance().moduleManager.copyME.state.getValue()) {
            release(); return false;
        }
        controlled = boat;
        var m = BoatFlightMath.motion(MC.player.getYRot(),
                InputConstants.isKeyDown(InputConstants.KEY_W), InputConstants.isKeyDown(InputConstants.KEY_S),
                InputConstants.isKeyDown(InputConstants.KEY_A), InputConstants.isKeyDown(InputConstants.KEY_D),
                InputConstants.isKeyDown(InputConstants.KEY_UP), InputConstants.isKeyDown(InputConstants.KEY_DOWN),
                speed.getValue(), vertical.getValue());
        Vec3 motion = new Vec3(m.x(), m.y(), m.z());
        if (!loaded(boat.getBoundingBox().move(motion))) motion = Vec3.ZERO;
        boat.setDeltaMovement(motion);
        return true;
    }
}
