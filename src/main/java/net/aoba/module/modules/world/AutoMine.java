/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.world;

import net.aoba.Aoba;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Holds vanilla block mining on the current crosshair target, without attacking entities. */
public final class AutoMine extends Module {
    private boolean automaticMining;

    public AutoMine() {
        super("AutoMine");
        setCategory(Category.of("World"));
        setDescription("Continuously mines the block under your crosshair at normal speed.");
    }

    /** Called by the vanilla continuous-attack hook. Never changes a real attack input. */
    public boolean continueAttack(boolean manualAttack) {
        boolean canMine = state.getValue() && MC.player != null && MC.player.isAlive() && MC.level != null
                && MC.gameMode != null && MC.gui.screen() == null && MC.isWindowActive()
                && MC.mouseHandler.isMouseGrabbed()
                && Aoba.getInstance().guiManager != null && !Aoba.getInstance().guiManager.isClickGuiOpen()
                && MC.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && !MC.level.getBlockState(hit.getBlockPos()).isAir();
        automaticMining = !manualAttack && canMine;
        return manualAttack || canMine;
    }

    @Override public void onEnable() { automaticMining = false; }
    @Override public void onDisable() {
        // Don't cancel a manual mining action held by the player.
        if (automaticMining && MC.gameMode != null && !MC.options.keyAttack.isDown())
            MC.gameMode.stopDestroyBlock();
        automaticMining = false;
    }
    @Override public void onToggle() { }
}
