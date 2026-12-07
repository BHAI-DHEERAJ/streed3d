/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render.spawnmap;

/** Coordinate-only projection. X increases east/right and Z increases south/down. */
public final class SpawnMapMath {
    public record Point(double x, double y) { }
    public record Projection(double centerX, double centerZ, double halfSpan) {
        /** Normalized screen position in a square, with north at the top. */
        public Point project(double x, double z) {
            return new Point(0.5 + (x - centerX) / (2 * halfSpan),
                    0.5 + (z - centerZ) / (2 * halfSpan));
        }
    }
    private SpawnMapMath() { }

    /** Center between player and origin and expand as needed to retain both markers. */
    public static Projection projection(double x, double z, double minimumHalfSpan) {
        double span = Math.max(minimumHalfSpan, Math.max(Math.abs(x), Math.abs(z)) * 0.6);
        return new Projection(x / 2, z / 2, Math.max(1, span));
    }

    public static double distance(double x, double z) { return Math.hypot(x, z); }

    /** Minecraft yaw zero is south, positive yaw turns toward west. */
    public static Point heading(double yawDegrees) {
        double radians = Math.toRadians(yawDegrees);
        return new Point(-Math.sin(radians), Math.cos(radians));
    }

    public static String relativeDirection(double x, double z) {
        if (Math.abs(x) < 0.5 && Math.abs(z) < 0.5) return "at origin";
        double angle = Math.atan2(x, -z);
        int sector = Math.floorMod((int) Math.round(angle / (Math.PI / 4)), 8);
        return new String[] { "N", "NE", "E", "SE", "S", "SW", "W", "NW" }[sector];
    }

    /** A 1/2/5 power-of-ten grid with around four intervals across the map. */
    public static double gridStep(double halfSpan) {
        double desired = halfSpan / 2;
        double magnitude = Math.pow(10, Math.floor(Math.log10(desired)));
        double n = desired / magnitude;
        return (n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10) * magnitude;
    }
}
