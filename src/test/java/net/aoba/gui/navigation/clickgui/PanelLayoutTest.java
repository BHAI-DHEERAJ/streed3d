package net.aoba.gui.navigation.clickgui;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class PanelLayoutTest {
    @Test void laysOutFourPanelsOnWideScreen() {
        var first = PanelLayout.position(0, 4, 1000, 600);
        var last = PanelLayout.position(3, 4, 1000, 600);
        assertThat(first.y()).isEqualTo(last.y());
        assertThat(last.x()).isGreaterThan(first.x());
        assertThat(first.maxListHeight()).isPositive();
    }
    @Test void wrapsOnNarrowScreenAndLimitsListHeight() {
        var first = PanelLayout.position(0, 4, 400, 600);
        var secondRow = PanelLayout.position(2, 4, 400, 600);
        assertThat(secondRow.x()).isEqualTo(first.x());
        assertThat(secondRow.y()).isGreaterThan(first.y());
        assertThat(secondRow.y() + secondRow.maxListHeight()).isLessThan(600);
    }
}
