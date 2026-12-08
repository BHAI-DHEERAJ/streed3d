/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.misc;

import java.util.ArrayList;
import java.util.List;
import net.aoba.Aoba;
import net.aoba.event.events.Render2DEvent;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.Render2DListener;
import net.aoba.event.listeners.TickListener;
import net.aoba.gui.GuiManager;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.EnumSetting;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.phys.Vec3;

/** Tick-resolution local input recording. It does not teleport or bypass server checks. */
public final class CopyME extends Module implements TickListener, Render2DListener {
    public enum Mode { Idle, Record, Play }
    private static final int MAX_FRAMES = 6000;
    private record Frame(Vec3 pos, float yaw, float pitch, boolean forward, boolean back, boolean left,
                         boolean right, boolean jump, boolean sneak, boolean sprint, boolean attack, boolean use) { }
    private final EnumSetting<Mode> mode = EnumSetting.<Mode>builder().id("copyme_mode").displayName("Mode")
            .description("Idle, Record, or Play. Close the GUI to start.").defaultValue(Mode.Idle).build();
    private final BooleanSetting repeat = BooleanSetting.builder().id("copyme_repeat").displayName("Repeat")
            .description("Repeat only if you finish near the recorded starting position.").defaultValue(false).build();
    private final List<Frame> frames = new ArrayList<>();
    private Mode current = Mode.Idle;
    private Object world, recordedWorld;
    private int index;
    private boolean syntheticMovement, replayAttack, lastAttack, lastUse;
    private String status = "Idle";
    public CopyME() {
        super("CopyME"); setCategory(Category.of("Misc"));
        setDescription("Record movement, view and held attack/use, then replay from the starting position.");
        addSettings(mode, repeat);
    }
    @Override public void onEnable() {
        mode.setValue(Mode.Idle); current = Mode.Idle; frames.clear(); world = recordedWorld = null; index = 0; status = "Idle";
        Aoba.getInstance().eventManager.AddListener(TickListener.class,this);
        Aoba.getInstance().eventManager.AddListener(Render2DListener.class,this);
    }
    @Override public void onDisable() {
        release(); frames.clear(); world = recordedWorld = null; mode.setValue(Mode.Idle); current = Mode.Idle;
        Aoba.getInstance().eventManager.RemoveListener(TickListener.class,this);
        Aoba.getInstance().eventManager.RemoveListener(Render2DListener.class,this);
    }
    @Override public void onToggle() { }
    @Override public void onTick(TickEvent.Post event) { }
    private void release() {
        replayAttack = lastAttack = lastUse = false;
        if (syntheticMovement) {
            syntheticMovement = false;
            var o = MC.options;
            for (KeyMapping key : new KeyMapping[] { o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint }) {
                var bound = InputConstants.getKey(key.saveString());
                boolean active = MC.isWindowActive() && MC.gui.screen() == null && !Aoba.getInstance().guiManager.isClickGuiOpen();
                boolean down = false;
                if (active && bound.getType() == InputConstants.Type.KEYSYM && bound.getValue() >= 0)
                    down = InputConstants.isKeyDown(MC.getWindow(), bound.getValue());
                else if (active && bound.getType() == InputConstants.Type.MOUSE && bound.getValue() >= 0)
                    down = GLFW.glfwGetMouseButton(MC.getWindow().handle(), bound.getValue()) == GLFW.GLFW_PRESS;
                key.setDown(down);
            }
        }
    }
    private void stop(String why) { release(); current = Mode.Idle; mode.setValue(Mode.Idle); status = why; }
    public boolean replayMining() { return state.getValue() && current == Mode.Play && replayAttack; }
    @Override public void onTick(TickEvent.Pre event) {
        if (MC.level == null || MC.player == null) { stop("World unavailable"); world = null; return; }
        if (world != MC.level) { release(); frames.clear(); recordedWorld = null; world = MC.level; current = Mode.Idle; mode.setValue(Mode.Idle); status = "World changed"; }
        if (mode.getValue() != current) {
            release(); current = mode.getValue(); index = 0;
            if (current == Mode.Record) { frames.clear(); recordedWorld = world; status = "Ready to record"; }
            else if (current == Mode.Play && (frames.isEmpty() || recordedWorld != world)) { stop("No recording in this world"); return; }
            else status = current.toString();
        }
        if (current == Mode.Idle) return;
        if (!MC.player.isAlive()) { stop("Stopped: player died"); return; }
        if (MC.gui.screen() != null || Aoba.getInstance().guiManager.isClickGuiOpen() || !MC.isWindowActive() || !MC.mouseHandler.isMouseGrabbed()) {
            release(); status = "Paused: screen or focus"; return;
        }
        if (current == Mode.Record) {
            if (frames.size() >= MAX_FRAMES) { stop("Recording limit reached"); return; }
            var o = MC.options;
            frames.add(new Frame(MC.player.position(), MC.player.getYRot(), MC.player.getXRot(), o.keyUp.isDown(), o.keyDown.isDown(),
                    o.keyLeft.isDown(), o.keyRight.isDown(), o.keyJump.isDown(), o.keyShift.isDown(), o.keySprint.isDown(),
                    o.keyAttack.isDown(), o.keyUse.isDown()));
            status = "Recording " + frames.size() + " ticks"; return;
        }
        if (Aoba.getInstance().moduleManager.autoMine.state.getValue() || Aoba.getInstance().moduleManager.autoSugarcane.state.getValue()) {
            stop("Stop AutoMine/AutoSugarcane first"); return;
        }
        if (index >= frames.size()) {
            release();
            if (repeat.getValue() && MC.player.position().distanceToSqr(frames.get(0).pos()) <= 2.25) index = 0;
            else { stop("Finished (return to start to play again)"); return; }
        }
        Frame frame = frames.get(index);
        if (MC.player.position().distanceToSqr(frame.pos()) > (index == 0 ? 2.25 : 9.0)) {
            stop(index == 0 ? "Return to recording start" : "Stopped: path diverged"); return;
        }
        MC.player.setYRot(frame.yaw()); MC.player.setXRot(frame.pitch());
        var o = MC.options;
        o.keyUp.setDown(frame.forward()); o.keyDown.setDown(frame.back()); o.keyLeft.setDown(frame.left()); o.keyRight.setDown(frame.right());
        o.keyJump.setDown(frame.jump()); o.keyShift.setDown(frame.sneak()); o.keySprint.setDown(frame.sprint()); syntheticMovement = true;
        replayAttack = frame.attack();
        if (frame.attack() && !lastAttack && MC.hitResult != null) IMC.startAttack();
        if (frame.use() && !lastUse && MC.hitResult != null) IMC.useItem();
        lastAttack = frame.attack(); lastUse = frame.use(); index++;
        status = "Playing " + index + "/" + frames.size();
    }
    @Override public void onRender(Render2DEvent event) {
        if (MC.player != null && MC.level != null)
            event.getRenderer().drawString("CopyME: " + status, 8, 215, GuiManager.foregroundColor.getValue(), GuiManager.fontSetting.getValue().getRenderer());
    }
}
