package net.aoba.module.modules.render;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class BrightnessPolicyTest {
    @Test void offLeavesVanillaBrightnessAlone() {
        assertThat(BrightnessPolicy.overrideGamma(false, false, 16)).isEmpty();
    }
    @Test void fullbrightUsesBoundedConfiguredValue() {
        assertThat(BrightnessPolicy.overrideGamma(true, false, 16)).hasValue(16);
        assertThat(BrightnessPolicy.overrideGamma(true, false, 500)).hasValue(100);
        assertThat(BrightnessPolicy.overrideGamma(true, false, -1)).hasValue(1);
    }
    @Test void xrayKeepsItsIndependentBrightnessOverride() {
        assertThat(BrightnessPolicy.overrideGamma(false, true, 16)).hasValue(99999.9);
        assertThat(BrightnessPolicy.overrideGamma(true, true, 16)).hasValue(99999.9);
    }
}
