/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.module.modules.render.storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/** Main-thread, incremental cache of accessible storage block positions. */
public final class LoadedStorageScan {
    private static final int CHUNKS_PER_TICK = 16, REFRESH_DELAY = 40;
    private final Map<ChunkRange.Chunk, List<BlockPos>> chunks = new LinkedHashMap<>();
    private List<ChunkRange.Chunk> queue = List.of();
    private ClientLevel world;
    private int centerX, centerZ, radius, cursor, cooldown;
    private boolean initialized;

    public void clear() {
        world = null; initialized = false; chunks.clear(); queue = List.of(); cursor = cooldown = 0;
    }
    public static boolean isStorage(BlockEntity block) {
        return block instanceof HopperBlockEntity || block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity
                || block instanceof EnderChestBlockEntity || block instanceof ShulkerBoxBlockEntity
                || block instanceof DispenserBlockEntity;
    }
    public void tick(ClientLevel level, BlockPos player, int renderDistance) {
        if (level == null || player == null) { clear(); return; }
        if (world != level) { clear(); world = level; }
        int x = player.getX() >> 4, z = player.getZ() >> 4, r = Math.max(0, renderDistance);
        if (!initialized || x != centerX || z != centerZ || r != radius) {
            centerX = x; centerZ = z; radius = r; initialized = true;
            chunks.keySet().removeIf(c -> !ChunkRange.contains(centerX, centerZ, radius, c.x(), c.z()));
            queue = ChunkRange.nearestFirst(x, z, r); cursor = cooldown = 0;
        }
        if (cursor >= queue.size()) {
            if (cooldown-- > 0) return;
            queue = ChunkRange.nearestFirst(centerX, centerZ, radius); cursor = 0;
        }
        int end = Math.min(queue.size(), cursor + CHUNKS_PER_TICK);
        while (cursor < end) {
            ChunkRange.Chunk key = queue.get(cursor++);
            LevelChunk chunk = level.getChunkSource().getChunkNow(key.x(), key.z());
            if (chunk == null) { chunks.remove(key); continue; }
            List<BlockPos> found = new ArrayList<>();
            for (BlockEntity block : chunk.getBlockEntities().values())
                if (isStorage(block)) found.add(block.getBlockPos().immutable());
            if (found.isEmpty()) chunks.remove(key); else chunks.put(key, List.copyOf(found));
        }
        if (cursor >= queue.size()) cooldown = REFRESH_DELAY;
    }
    public boolean matchesWorld(ClientLevel level) { return world != null && world == level; }
    public Iterable<List<BlockPos>> chunks() { return chunks.values(); }
    public boolean includes(BlockPos pos) {
        return initialized && ChunkRange.contains(centerX, centerZ, radius, pos.getX() >> 4, pos.getZ() >> 4);
    }
}
