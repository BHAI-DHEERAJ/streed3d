package net.aoba.module.modules.render.base;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class BaseEvidenceTest {
    @Test void naturalGrowthAloneDoesNotSuggestABase() {
        assertThat(BaseEvidence.score(new BaseEvidence.Counts(0, 0, 0, 0, 100)).score()).isZero();
    }
    @Test void mixedEvidenceIsStrongerAndExplained() {
        var result = BaseEvidence.score(new BaseEvidence.Counts(2, 2, 3, 4, 8));
        assertThat(result.score()).isEqualTo(44);
        assertThat(result.reasons()).contains("storage 2", "redstone/machines 2", "crafted blocks 3", "obsidian 4", "growth 8");
    }
    @Test void scoreIsBounded() {
        assertThat(BaseEvidence.score(new BaseEvidence.Counts(100, 100, 100, 100, 100)).score()).isEqualTo(100);
    }
}
