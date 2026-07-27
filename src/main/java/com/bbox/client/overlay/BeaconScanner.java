package com.bbox.client.overlay;

import com.bbox.Config;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Finds beacon block entities in nearby loaded chunks and, for each, computes its
 * effect range from the pyramid beneath it. Runs on the client tick thread; the
 * render thread reads the snapshot.
 *
 * <p>Beacon block entities live in loaded chunks and are synced to the client, so
 * this needs no server support. The pyramid level (and therefore the range) is
 * recomputed from the blocks directly, exactly as vanilla does, because the level
 * value itself is not conveniently exposed client-side.
 *
 * <p>Note: this reflects the range implied by the pyramid; it does not check whether
 * the beacon's view of the sky is obstructed (which would deactivate it).
 */
public final class BeaconScanner {

    private static final int RESCAN_TICKS = 20;

    /** A beacon and its computed effect box bounds (range in blocks, world Y limits). */
    public record Beacon(BlockPos pos, int range, int worldMinY, int worldMaxY) {}

    private static volatile List<Beacon> beacons = List.of();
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
        int r = Config.BEACON_SCAN_RADIUS.get();
        int ccx = center.getX() >> 4;
        int ccz = center.getZ() >> 4;
        List<Beacon> found = new ArrayList<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int cx = ccx + dx;
                int cz = ccz + dz;
                if (!level.getChunkSource().hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof BeaconBlockEntity) {
                        BlockPos pos = be.getBlockPos();
                        int levels = pyramidLevel(level, pos);
                        if (levels > 0) {
                            // Vanilla: effect range = levels * 10 + 10.
                            found.add(new Beacon(pos.immutable(), levels * 10 + 10,
                                    level.getMinY(), level.getMaxY()));
                        }
                    }
                }
            }
        }
        beacons = List.copyOf(found);
    }

    /**
     * Number of complete pyramid layers (0-4) below the beacon, mirroring vanilla:
     * each layer L requires the full (2L+1)x(2L+1) square of beacon-base blocks at
     * y = beaconY - L, counting only consecutive complete layers from the top down.
     */
    private static int pyramidLevel(ClientLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int levels = 0;
        for (int layer = 1; layer <= 4; layer++) {
            int y = pos.getY() - layer;
            if (y < level.getMinY()) {
                break;
            }
            boolean complete = true;
            for (int x = pos.getX() - layer; x <= pos.getX() + layer && complete; x++) {
                for (int z = pos.getZ() - layer; z <= pos.getZ() + layer; z++) {
                    if (!level.getBlockState(m.set(x, y, z)).is(BlockTags.BEACON_BASE_BLOCKS)) {
                        complete = false;
                        break;
                    }
                }
            }
            if (!complete) {
                break;
            }
            levels = layer;
        }
        return levels;
    }

    public static List<Beacon> snapshot() {
        return beacons;
    }

    private BeaconScanner() {}
}
