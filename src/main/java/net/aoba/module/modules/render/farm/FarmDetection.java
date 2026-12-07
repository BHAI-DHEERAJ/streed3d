/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render.farm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Heuristic clustering of farm components; no claim of player-placement provenance. */
public final class FarmDetection {
    public enum Kind { CIRCUIT, MACHINE, COLLECTION, RAIL, CROP, CONTEXT }
    public record Point(int x, int y, int z) { }
    public record Candidate(Point point, Kind kind, String name) { }
    public record Structure(List<Candidate> blocks, int score) { }
    private FarmDetection() { }

    public static List<Structure> detect(List<Candidate> candidates, int threshold) {
        Map<Point, Candidate> remaining = new HashMap<>();
        for (Candidate c : candidates) remaining.put(c.point(), c);
        List<Structure> result = new ArrayList<>();
        // Follow input order rather than hash iteration for reproducible results.
        for (Candidate first : candidates) {
            if (remaining.remove(first.point()) == null) continue;
            List<Candidate> group = new ArrayList<>();
            ArrayDeque<Candidate> queue = new ArrayDeque<>();
            queue.add(first);
            while (!queue.isEmpty()) {
                Candidate current = queue.removeFirst();
                group.add(current);
                Point p = current.point();
                for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
                    if (x*x + y*y + z*z > 9 || (x == 0 && y == 0 && z == 0)) continue;
                    Candidate next = remaining.remove(new Point(p.x()+x, p.y()+y, p.z()+z));
                    if (next != null) queue.addLast(next);
                }
            }
            int strong = 0, crops = 0, collections = 0;
            Set<Kind> kinds = new HashSet<>();
            for (Candidate c : group) {
                kinds.add(c.kind());
                if (c.kind() == Kind.CROP) crops++;
                if (c.kind() == Kind.COLLECTION) collections++;
                if (c.kind() == Kind.CIRCUIT || c.kind() == Kind.MACHINE || c.kind() == Kind.COLLECTION) strong++;
            }
            // Isolated terrain/containers never qualify merely by lowering the threshold.
            if (group.size() < 3 || (strong < 2 && crops < 8)) continue;
            int score = Math.min(strong, 10) * 2 + Math.min(crops, 12) + Math.max(0, kinds.size()-1) * 2;
            if (collections >= 3) score += 2;
            if (collections >= 2 && kinds.contains(Kind.MACHINE)) score += 4;
            if (score >= threshold) result.add(new Structure(List.copyOf(group), score));
        }
        return result;
    }
}
