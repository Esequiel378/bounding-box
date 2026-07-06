package com.bbox.client.overlay;

import com.bbox.Config;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Finds mob-spawner block entities in nearby loaded chunks and caches their
 * positions. Runs on the client tick thread; the render thread reads the snapshot.
 *
 * Spawner block entities are synced to the client automatically (they live in
 * loaded chunks), so this needs no server support.
 */
public final class SpawnerScanner {

    private static final int RESCAN_TICKS = 20;

    private static volatile List<BlockPos> spawners = List.of();
    private static BlockPos lastOrigin;
    private static int ticks;

    /** Call once per client tick. Rescans on block-boundary crossing or ~once/second. */
    public static void maybeRescan(ClientLevel level, BlockPos playerPos) {
        ticks++;
        boolean moved = !playerPos.equals(lastOrigin);
        if (!moved && ticks < RESCAN_TICKS) {
            return;
        }
        ticks = 0;
        lastOrigin = playerPos.immutable();
        scan(level, playerPos);
    }

    private static void scan(ClientLevel level, BlockPos center) {
        int r = Config.SPAWNER_SCAN_RADIUS.get();
        int ccx = center.getX() >> 4;
        int ccz = center.getZ() >> 4;
        List<BlockPos> found = new ArrayList<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int cx = ccx + dx;
                int cz = ccz + dz;
                if (!level.getChunkSource().hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof SpawnerBlockEntity) {
                        found.add(be.getBlockPos().immutable());
                    }
                }
            }
        }
        spawners = List.copyOf(found);
    }

    public static List<BlockPos> snapshot() {
        return spawners;
    }

    private SpawnerScanner() {}
}
