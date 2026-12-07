package net.aoba.gui.navigation.clickgui;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class BrowserLayoutTest {
    @Test void centersAndConstrainsTheBrowser() {
        var large = BrowserLayout.bounds(1920, 1080);
        assertThat(large.width()).isEqualTo(660);
        assertThat(large.height()).isEqualTo(460);
        assertThat(large.x() * 2 + large.width()).isEqualTo(1920);
        assertThat(large.y() * 2 + large.height()).isEqualTo(1080);
        var small = BrowserLayout.bounds(400, 300);
        assertThat(small.width()).isEqualTo(380);
        assertThat(small.height()).isEqualTo(280);
        assertThat(small.x()).isEqualTo(10);
        assertThat(small.y()).isEqualTo(10);
    }
    @Test void filtersByCategoryAndCaseInsensitiveSearch() {
        assertThat(BrowserLayout.matches("Fullbright", "Render", null, " BRIGHT ")).isTrue();
        assertThat(BrowserLayout.matches("Fullbright", "Render", "Render", "full")).isTrue();
        assertThat(BrowserLayout.matches("Fullbright", "Render", "Combat", "full")).isFalse();
        assertThat(BrowserLayout.matches("Fullbright", "Render", "Render", "zoom")).isFalse();
        assertThat(BrowserLayout.matches("Zoom", "Render", null, null)).isTrue();
    }
}
