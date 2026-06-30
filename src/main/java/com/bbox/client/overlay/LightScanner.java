package com.bbox.client.overlay;

import com.bbox.Config;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Computes spawnable/lit surfaces near the player and caches the result. Runs on the
 * client TICK thread (never per frame); the render thread only reads the snapshot.
 */
public final class LightScanner {

    /** Spawn risk of a surface. */
    public enum Spawn {
        NEVER,   // block light keeps it safe at all times
        NIGHT,   // dark of block light, but currently lit by sky → spawns only at night
        ALWAYS   // fully dark → spawns any time
    }

    public record Marker(int x, int y, int z, int light, Spawn spawn) {}

    private static final int MAX_MARKERS = 4000;

    private static volatile List<Marker> markers = List.of();
    private static BlockPos lastOrigin;
    private static int ticks;

    /** Call once per client tick. Rescans on block-boundary crossing or after the interval. */
    public static void maybeRescan(ClientLevel level, BlockPos playerPos) {
        ticks++;
        boolean moved = !playerPos.equals(lastOrigin);
        if (!moved && ticks < Config.LIGHT_RESCAN_TICKS.get()) {
            return;
        }
        ticks = 0;
        lastOrigin = playerPos.immutable();
        scan(level, playerPos);
    }

    private static void scan(ClientLevel level, BlockPos center) {
        int r = Config.LIGHT_RADIUS.get();
        int threshold = Config.LIGHT_THRESHOLD.get();
        // Cross mode only wants spawnable spots; numbers mode is a light meter over every surface.
        boolean allSurfaces = Config.LIGHT_SHOW_NUMBERS.get();
        int vUp = Math.min(r, 8);
        int vDown = Math.min(r, 16);
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();

        List<Marker> out = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();

        outer:
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -vDown; dy <= vUp; dy++) {
                    int x = cx + dx, y = cy + dy, z = cz + dz;

                    below.set(x, y - 1, z);
                    BlockState floor = level.getBlockState(below);
                    if (!floor.isFaceSturdy(level, below, Direction.UP)) {
                        continue;
                    }

                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    FluidState fluid = state.getFluidState();
                    if (!NaturalSpawner.isValidEmptySpawnBlock(level, pos, state, fluid, EntityType.ZOMBIE)) {
                        continue;
                    }

                    int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
                    Spawn spawn;
                    if (blockLight > threshold) {
                        spawn = Spawn.NEVER;
                    } else if (level.getBrightness(LightLayer.SKY, pos) > threshold) {
                        spawn = Spawn.NIGHT;
                    } else {
                        spawn = Spawn.ALWAYS;
                    }

                    if (!allSurfaces && spawn == Spawn.NEVER) {
                        continue; // crosses: only mark danger spots
                    }

                    out.add(new Marker(x, y, z, blockLight, spawn));
                    if (out.size() >= MAX_MARKERS) {
                        break outer;
                    }
                }
            }
        }
        markers = List.copyOf(out);
    }

    public static List<Marker> snapshot() {
        return markers;
    }

    private LightScanner() {}
}
