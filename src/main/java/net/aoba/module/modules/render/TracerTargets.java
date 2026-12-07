/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

final class TracerTargets {
    private TracerTargets() { }
    static boolean isTarget(Entity entity, Player localPlayer, Entity camera, double rangeSquared) {
        if (!(entity instanceof Player) || entity == localPlayer || entity == camera) return false;
        return TracerTargetPolicy.accepts(true, false, false, entity.isAlive(), entity.isRemoved(),
                localPlayer.distanceToSqr(entity), rangeSquared);
    }
}
