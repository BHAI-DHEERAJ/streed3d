/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.movement.boatfly;

/** Camera-relative movement without faster diagonal travel. */
public final class BoatFlightMath {
    public record Motion(double x, double y, double z) { }
    private BoatFlightMath() { }
    public static Motion motion(float yaw, boolean forward, boolean back, boolean left, boolean right,
                                boolean up, boolean down, double horizontalSpeed, double verticalSpeed) {
        double f = (forward ? 1 : 0) - (back ? 1 : 0);
        double r = (right ? 1 : 0) - (left ? 1 : 0);
        double length = Math.hypot(f, r);
        if (length > 0) { f /= length; r /= length; }
        double angle = Math.toRadians(yaw), sin = Math.sin(angle), cos = Math.cos(angle);
        return new Motion((-sin * f + cos * r) * horizontalSpeed,
                ((up ? 1 : 0) - (down ? 1 : 0)) * verticalSpeed,
                (cos * f + sin * r) * horizontalSpeed);
    }
}
