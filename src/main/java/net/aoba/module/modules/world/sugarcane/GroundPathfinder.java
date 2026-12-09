/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.world.sugarcane;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Incremental, bounded four-neighbour BFS on a flat walking surface. */
public final class GroundPathfinder {
    public record Cell(int x, int z) { }
    public enum Result { SEARCHING, FOUND, NO_PATH }
    private final ArrayDeque<Cell> queue = new ArrayDeque<>();
    private final Map<Cell, Cell> parents = new HashMap<>();
    private final Cell start;
    private final int radius, maxNodes;
    private List<Cell> path = List.of();
    private Result result = Result.SEARCHING;
    public GroundPathfinder(Cell start, int radius, int maxNodes) {
        this.start = start; this.radius = radius; this.maxNodes = maxNodes;
        queue.add(start); parents.put(start, start);
    }
    public Result step(int budget, Predicate<Cell> safe, Predicate<Cell> goal) {
        if (result != Result.SEARCHING) return result;
        while (budget-- > 0 && !queue.isEmpty()) {
            Cell current = queue.removeFirst();
            if (!safe.test(current)) continue;
            if (goal.test(current)) {
                ArrayList<Cell> reversed = new ArrayList<>();
                for (Cell c = current; !c.equals(start); c = parents.get(c)) reversed.add(c);
                Collections.reverse(reversed); path = List.copyOf(reversed);
                return result = Result.FOUND;
            }
            for (int[] dir : DIRECTIONS) {
                Cell next = new Cell(current.x() + dir[0], current.z() + dir[1]);
                if (Math.abs(next.x() - start.x()) > radius || Math.abs(next.z() - start.z()) > radius
                        || parents.containsKey(next) || parents.size() >= maxNodes) continue;
                parents.put(next, current); queue.addLast(next);
            }
        }
        if (queue.isEmpty()) result = Result.NO_PATH;
        return result;
    }
    public List<Cell> path() { return path; }
    private static final int[][] DIRECTIONS = {{1,0},{-1,0},{0,1},{0,-1}};
}
