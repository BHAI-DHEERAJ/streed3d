package net.aoba.module.modules.world.sugarcane;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class SugarcanePolicyTest {
    @Test void acceptsOnlyTheSecondBlock() {
        assertThat(SugarcanePolicy.mayHarvest(true, true, true, true, false)).isTrue();
        assertThat(SugarcanePolicy.mayHarvest(true, true, false, true, false)).isFalse();
        assertThat(SugarcanePolicy.mayHarvest(true, true, true, true, true)).isFalse();
    }
    @Test void unloadedOrNonCaneBlocksFailClosed() {
        assertThat(SugarcanePolicy.mayHarvest(false, true, true, true, false)).isFalse();
        assertThat(SugarcanePolicy.mayHarvest(true, false, true, true, false)).isFalse();
        assertThat(SugarcanePolicy.mayHarvest(true, true, true, false, false)).isFalse();
    }
}
