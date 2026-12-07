package net.aoba.module.modules.render;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class TracerTargetsTest {
    @Test void acceptsOnlyLiveOtherPlayersInRange() {
        assertThat(TracerTargetPolicy.accepts(true, false, false, true, false, 25, 25)).isTrue();
        assertThat(TracerTargetPolicy.accepts(false, false, false, true, false, 25, 25)).isFalse();
        assertThat(TracerTargetPolicy.accepts(true, true, false, true, false, 0, 25)).isFalse();
        assertThat(TracerTargetPolicy.accepts(true, false, true, true, false, 0, 25)).isFalse();
        assertThat(TracerTargetPolicy.accepts(true, false, false, false, false, 0, 25)).isFalse();
        assertThat(TracerTargetPolicy.accepts(true, false, false, true, true, 0, 25)).isFalse();
        assertThat(TracerTargetPolicy.accepts(true, false, false, true, false, 26, 25)).isFalse();
    }
}
