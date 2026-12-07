package net.aoba.module.modules.render.spawnmap;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class SpawnMapMathTest {
    @Test void zeroAndNegativeCoordinatesAreProjectedCorrectly() {
        var zero = SpawnMapMath.projection(0, 0, 64);
        assertThat(zero.project(0, 0).x()).isEqualTo(0.5);
        assertThat(zero.project(0, 0).y()).isEqualTo(0.5);
        var p = SpawnMapMath.projection(-1000, -300, 64);
        assertThat(p.project(-1000, -300).x()).isLessThan(p.project(0, 0).x());
        assertThat(p.project(-1000, -300).y()).isLessThan(p.project(0, 0).y());
        assertThat(p.project(-1000, -300).x()).isBetween(0.0, 1.0);
        assertThat(p.project(0, 0).x()).isBetween(0.0, 1.0);
    }
    @Test void farCoordinatesAutomaticallyFitBothMarkers() {
        var p = SpawnMapMath.projection(30_000_000, -30_000_000, 16);
        for (var point : new SpawnMapMath.Point[] {p.project(0, 0), p.project(30_000_000, -30_000_000)}) {
            assertThat(point.x()).isBetween(0.0, 1.0);
            assertThat(point.y()).isBetween(0.0, 1.0);
        }
        assertThat(p.halfSpan()).isGreaterThan(16);
    }
    @Test void distanceDirectionAndHeadingFollowMinecraftAxes() {
        assertThat(SpawnMapMath.distance(-3, 4)).isEqualTo(5);
        assertThat(SpawnMapMath.relativeDirection(0, -10)).isEqualTo("N");
        assertThat(SpawnMapMath.relativeDirection(10, 10)).isEqualTo("SE");
        assertThat(SpawnMapMath.relativeDirection(-10, 0)).isEqualTo("W");
        assertThat(SpawnMapMath.relativeDirection(0, 0)).isEqualTo("at origin");
        assertThat(SpawnMapMath.heading(0).y()).isEqualTo(1);
        assertThat(SpawnMapMath.heading(90).x()).isEqualTo(-1);
    }
    @Test void gridSpacingIsPositiveAndBounded() {
        for (double span : new double[] { 16, 64, 1000, 18000000 }) {
            double step = SpawnMapMath.gridStep(span);
            assertThat(step).isGreaterThanOrEqualTo(span / 2);
            assertThat(step).isLessThanOrEqualTo(span);
        }
    }
}
