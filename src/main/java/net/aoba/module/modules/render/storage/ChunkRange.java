/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Chunk-square bounds in the same units as the client's effective render distance. */
public final class ChunkRange {
    public record Chunk(int x, int z) { }
    private ChunkRange() { }
    public static boolean contains(int centerX, int centerZ, int radius, int x, int z) {
        return Math.abs((long) x - centerX) <= radius && Math.abs((long) z - centerZ) <= radius;
    }
    public static List<Chunk> nearestFirst(int centerX, int centerZ, int radius) {
        List<Chunk> result = new ArrayList<>();
        for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++)
            result.add(new Chunk(centerX + dx, centerZ + dz));
        result.sort(Comparator.comparingLong(c -> {
            long dx = (long) c.x() - centerX, dz = (long) c.z() - centerZ;
            return dx * dx + dz * dz;
        }));
        return result;
    }
}
