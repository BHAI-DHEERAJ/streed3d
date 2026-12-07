/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

/** Testable selection rules, independent of game initialization. */
final class TracerTargetPolicy {
    private TracerTargetPolicy() { }
    static boolean accepts(boolean isPlayer, boolean isSelf, boolean isCamera, boolean alive,
                           boolean removed, double distanceSquared, double rangeSquared) {
        return isPlayer && !isSelf && !isCamera && alive && !removed && distanceSquared <= rangeSquared;
    }
}
