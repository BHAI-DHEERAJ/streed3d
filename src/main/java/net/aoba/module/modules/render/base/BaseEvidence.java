/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render.base;

import java.util.ArrayList;
import java.util.List;

/** Bounded evidence score, not a statistical probability or proof of placement. */
public final class BaseEvidence {
    public record Counts(int storage, int redstone, int crafted, int obsidian, int growth) { }
    public record Result(int score, List<String> reasons) { }
    private BaseEvidence() { }

    public static Result score(Counts counts) {
        List<String> reasons = new ArrayList<>();
        int score = 0;
        if (counts.storage() > 0) {
            score += Math.min(30, counts.storage() * 6);
            reasons.add("storage " + counts.storage());
        }
        if (counts.redstone() > 0) {
            score += Math.min(25, counts.redstone() * 5);
            reasons.add("redstone/machines " + counts.redstone());
        }
        if (counts.crafted() > 0) {
            score += Math.min(25, counts.crafted() * 2);
            reasons.add("crafted blocks " + counts.crafted());
        }
        if (counts.obsidian() >= 4) {
            score += Math.min(15, counts.obsidian());
            reasons.add("obsidian " + counts.obsidian());
        }
        // Natural growth is weak context only, and never flags a chunk by itself.
        if (counts.growth() >= 4 && score > 0) {
            score += Math.min(5, counts.growth() / 4);
            reasons.add("growth " + counts.growth());
        }
        if (counts.storage() > 0 && counts.redstone() > 0) score += 10;
        return new Result(Math.min(100, score), List.copyOf(reasons));
    }
}
