package net.aoba.module.modules.movement.boatfly;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class BoatFlightMathTest {
    private static final double EPS = 0.00001;
    @Test void cardinalDirectionsFollowCamera() {
        var forward = BoatFlightMath.motion(0, true, false, false, false, false, false, 1, .2);
        assertThat(forward.x()).isCloseTo(0, org.assertj.core.data.Offset.offset(EPS));
        assertThat(forward.z()).isCloseTo(1, org.assertj.core.data.Offset.offset(EPS));
        var right = BoatFlightMath.motion(90, false, false, false, true, false, false, 1, .2);
        assertThat(right.x()).isCloseTo(0, org.assertj.core.data.Offset.offset(EPS));
        assertThat(right.z()).isCloseTo(1, org.assertj.core.data.Offset.offset(EPS));
    }
    @Test void diagonalIsNormalizedAndOppositesCancel() {
        var diag = BoatFlightMath.motion(45, true, false, true, false, true, false, .5, .2);
        assertThat(Math.hypot(diag.x(), diag.z())).isCloseTo(.5, org.assertj.core.data.Offset.offset(EPS));
        assertThat(diag.y()).isEqualTo(.2);
        var neutral = BoatFlightMath.motion(35, true, true, true, true, true, true, .5, .2);
        assertThat(neutral.x()).isEqualTo(0.0);
        assertThat(neutral.y()).isEqualTo(0.0);
        assertThat(neutral.z()).isEqualTo(0.0);
    }
}
