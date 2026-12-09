package net.aoba.module.modules.world.sugarcane;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.Set;
import org.junit.jupiter.api.Test;
import net.aoba.module.modules.world.sugarcane.GroundPathfinder.Cell;
import net.aoba.module.modules.world.sugarcane.GroundPathfinder.Result;

class GroundPathfinderTest {
    @Test void findsAWalkingDetourIncrementally() {
        var start = new Cell(0, 0); var target = new Cell(2, 0);
        var finder = new GroundPathfinder(start, 4, 100);
        var blocked = Set.of(new Cell(1, 0));
        assertThat(finder.step(1, c -> !blocked.contains(c), target::equals)).isEqualTo(Result.SEARCHING);
        while (finder.step(2, c -> !blocked.contains(c), target::equals) == Result.SEARCHING) { }
        assertThat(finder.path()).hasSize(4).endsWith(target).doesNotContain(new Cell(1,0));
    }
    @Test void noPathAcrossUnsafeCellsAndLimits() {
        var finder = new GroundPathfinder(new Cell(0,0), 2, 25);
        Result result;
        do { result = finder.step(3, c -> c.x() == 0, c -> c.x() == 2); } while (result == Result.SEARCHING);
        assertThat(result).isEqualTo(Result.NO_PATH);
        assertThat(finder.path()).isEmpty();
    }
}
