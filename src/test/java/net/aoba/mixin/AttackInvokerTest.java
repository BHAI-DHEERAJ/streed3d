package net.aoba.mixin;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** A same-named bridge can overwrite the target and recurse on every attack. */
class AttackInvokerTest {
    @Test void attackInvokerHasDistinctNameAndPlaybackUsesIt() throws Exception {
        String invoker = Files.readString(Path.of("src/main/java/net/aoba/mixin/interfaces/IMinecraft.java")).replace("\r\n", "\n");
        String playback = Files.readString(Path.of("src/main/java/net/aoba/module/modules/misc/CopyME.java"));
        assertThat(invoker).contains("@Invoker(\"startAttack\")\n    boolean aoba$invokeStartAttack();");
        assertThat(invoker).doesNotContain("boolean startAttack();");
        assertThat(playback).contains("IMC.aoba$invokeStartAttack()");
    }
}
