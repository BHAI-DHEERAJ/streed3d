package net.aoba.gui.navigation.clickgui;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ClassicLayoutTest {
    @Test void clampKeepsPanelsOnScreen() {
        var b = ClassicLayout.clamp(-20, -30, 100, 200, 800, 600);
        assertThat(b.x()).isEqualTo(0);
        assertThat(b.y()).isEqualTo(-30);
        assertThat(b.width()).isEqualTo(100);
        assertThat(b.height()).isEqualTo(200);
    }

    @Test void clampAllowsScrollingPastTheBottom() {
        var b = ClassicLayout.clamp(900, 5000, 100, 200, 800, 600);
        assertThat(b.x()).isEqualTo(700);
        assertThat(b.y()).isEqualTo(570);
    }

    @Test void clampCapsWidthToScreen() {
        var b = ClassicLayout.clamp(0, 0, 1000, 100, 800, 600);
        assertThat(b.width()).isEqualTo(800);
        assertThat(b.x()).isEqualTo(0);
    }
}
