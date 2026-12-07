/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render;

import java.util.OptionalDouble;

/** Selects an ephemeral render override; an empty result leaves vanilla gamma untouched. */
public final class BrightnessPolicy {
    private static final double XRAY_GAMMA = 99999.9;
    private BrightnessPolicy() { }

    public static OptionalDouble overrideGamma(boolean fullbright, boolean xray, double brightness) {
        if (xray) return OptionalDouble.of(XRAY_GAMMA);
        if (fullbright) return OptionalDouble.of(Math.max(1, Math.min(100, brightness)));
        return OptionalDouble.empty();
    }
}
