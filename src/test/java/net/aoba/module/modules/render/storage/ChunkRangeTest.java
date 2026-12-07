package net.aoba.module.modules.render.storage;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ChunkRangeTest {
    @Test void boundsIncludeCornersAndSupportNegativeChunks() {
        assertThat(ChunkRange.contains(-5, -4, 8, -13, 4)).isTrue();
        assertThat(ChunkRange.contains(-5, -4, 8, -14, 4)).isFalse();
        assertThat(ChunkRange.contains(-5, -4, 8, -13, 5)).isFalse();
    }
    @Test void queueCoversFullRadiusNearestFirst() {
        var chunks = ChunkRange.nearestFirst(-5, 3, 2);
        assertThat(chunks).hasSize(25).doesNotHaveDuplicates();
        assertThat(chunks.get(0)).isEqualTo(new ChunkRange.Chunk(-5, 3));
        assertThat(chunks).contains(new ChunkRange.Chunk(-7, 1), new ChunkRange.Chunk(-3, 5));
    }
}
