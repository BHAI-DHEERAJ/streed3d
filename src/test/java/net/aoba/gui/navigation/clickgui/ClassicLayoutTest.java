package net.aoba.gui.navigation.clickgui;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ClassicLayoutTest {
    @Test void categoryDefaultsFitScreenAndAreSeparate() {
        var movement = ClassicLayout.category(0, 1280, 720);
        var render = ClassicLayout.category(1, 1280, 720);
        var world = ClassicLayout.category(4, 1280, 720);
        assertThat(render.x()).isGreaterThan(movement.x() + movement.width());
        assertThat(world.y()).isEqualTo(movement.y());
        assertThat(world.x()).isGreaterThan(render.x());
        assertThat(world.y() + world.height()).isLessThanOrEqualTo(720);
    }
    @Test void clampsOffscreenWindowsAfterResolutionChange() {
        var b = ClassicLayout.clamp(900, -20, 270, 320, 400, 250);
        assertThat(b.x()).isEqualTo(130);
        assertThat(b.y()).isZero();
        assertThat(b.height()).isEqualTo(250);
    }
}
