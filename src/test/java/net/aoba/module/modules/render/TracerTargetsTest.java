package net.aoba.module.modules.render;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

class TracerTargetsTest {
    @Test void targetsOnlyLiveOtherPlayersInRange() {
        Player local = mock(Player.class);
        Player other = mock(Player.class);
        Entity mob = mock(Entity.class);
        when(other.isAlive()).thenReturn(true);
        when(local.distanceToSqr(other)).thenReturn(25.0);
        assertThat(TracerTargets.isTarget(other, local, local, 25)).isTrue();
        assertThat(TracerTargets.isTarget(other, local, local, 24)).isFalse();
        assertThat(TracerTargets.isTarget(local, local, local, 100)).isFalse();
        assertThat(TracerTargets.isTarget(other, local, other, 100)).isFalse();
        assertThat(TracerTargets.isTarget(mob, local, local, 100)).isFalse();
        when(other.isRemoved()).thenReturn(true);
        assertThat(TracerTargets.isTarget(other, local, local, 100)).isFalse();
    }
}
