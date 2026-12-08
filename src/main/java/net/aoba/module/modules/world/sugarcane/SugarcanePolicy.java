/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.world.sugarcane;

/** Fail-closed selection rule: only the second block of a loaded column may be mined. */
public final class SugarcanePolicy {
    private SugarcanePolicy() { }
    public static boolean mayHarvest(boolean targetCane, boolean belowLoaded, boolean belowCane,
                                     boolean twoBelowLoaded, boolean twoBelowCane) {
        return targetCane && belowLoaded && belowCane && twoBelowLoaded && !twoBelowCane;
    }
}
