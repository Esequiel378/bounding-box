package com.bbox.server;

import com.bbox.Config;
import com.bbox.farm.ThroughputCounter;
import com.bbox.farm.Unit;
import com.bbox.net.ThroughputPayload;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import org.slf4j.Logger;

/**
 * Server-side registry of active throughput taps, keyed by the hopper position
 * (per dimension). All access is on the server thread — hopper ticks, block
 * events, and the push tick all run there — so plain maps are fine.
 *
 * <p>Stats are ephemeral: this static state starts empty every server launch,
 * which is exactly the "reset on restart" the design calls for.
 */
public final class ThroughputTracker {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record Tap(ThroughputCounter counter, Unit unit) {}

    private static final Map<GlobalPos, Tap> TAPS = new HashMap<>();

    // Resolved lazily from config block IDs; invalidated on config reload.
    private static volatile Map<Block, Unit> markerCache;

    /** Called from the hopper mixin when a marked hopper pushes one item out. */
    public static void onEject(Level level, BlockPos hopperPos) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Unit unit = unitFor(level.getBlockState(hopperPos.above()).getBlock());
        if (unit == null) {
            return;
        }
        long now = level.getGameTime() * 50L;
        GlobalPos key = GlobalPos.of(serverLevel.dimension(), hopperPos.immutable());
        Tap tap = TAPS.get(key);
        if (tap == null || tap.unit != unit) {
            tap = new Tap(new ThroughputCounter(windowMillis(), now), unit);
            TAPS.put(key, tap);
        }
        tap.counter.record(now);
    }

    /** Right-click on a marker: returns the tap's counter, or null if none yet. */
    public static ThroughputCounter counterAtMarker(ServerLevel level, BlockPos markerPos) {
        Tap tap = TAPS.get(GlobalPos.of(level.dimension(), markerPos.below()));
        return tap == null ? null : tap.counter;
    }

    /** Break + replace resets everything: drop the tap under a broken marker. */
    public static void removeAtMarker(ServerLevel level, BlockPos markerPos) {
        TAPS.remove(GlobalPos.of(level.dimension(), markerPos.below()));
    }

    /** Live taps in this dimension, dropping any whose marker no longer exists. */
    public static List<ThroughputPayload.Tap> snapshot(ServerLevel level) {
        long now = level.getGameTime() * 50L;
        List<ThroughputPayload.Tap> out = new ArrayList<>();
        Iterator<Map.Entry<GlobalPos, Tap>> it = TAPS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<GlobalPos, Tap> e = it.next();
            if (!e.getKey().dimension().equals(level.dimension())) {
                continue;
            }
            BlockPos hopperPos = e.getKey().pos();
            BlockPos markerPos = hopperPos.above();
            // Don't touch unloaded chunks: absence there means "not simulated",
            // not "marker removed" — deleting would wrongly reset on walk-away.
            if (!level.hasChunkAt(markerPos)) {
                continue;
            }
            Tap tap = e.getValue();
            // Drop the tap if the marker changed unit OR the hopper under it is
            // gone (removing the hopper alone would otherwise leak a frozen tap).
            if (unitFor(level.getBlockState(markerPos).getBlock()) != tap.unit
                    || !(level.getBlockState(hopperPos).getBlock() instanceof HopperBlock)) {
                it.remove();
                continue;
            }
            out.add(new ThroughputPayload.Tap(
                    markerPos.getX(), markerPos.getY(), markerPos.getZ(),
                    tap.unit.ordinal(), (float) tap.counter.rate(now, tap.unit)));
        }
        return out;
    }

    private static long windowMillis() {
        return Config.THROUGHPUT_WINDOW_MINUTES.get() * 60_000L;
    }

    static Unit unitFor(Block block) {
        Map<Block, Unit> map = markerCache;
        if (map == null) {
            map = buildMarkerMap();
            markerCache = map;
        }
        return map.get(block);
    }

    public static void invalidateMarkers() {
        markerCache = null;
    }

    private static Map<Block, Unit> buildMarkerMap() {
        Map<Block, Unit> map = new IdentityHashMap<>();
        put(map, Config.MARKER_SECOND_ID.get(), Unit.SECOND);
        put(map, Config.MARKER_MINUTE_ID.get(), Unit.MINUTE);
        put(map, Config.MARKER_HOUR_ID.get(), Unit.HOUR);
        return map;
    }

    private static void put(Map<Block, Unit> map, String id, Unit unit) {
        Identifier rl = Identifier.tryParse(id);
        Block block = rl == null ? Blocks.AIR : BuiltInRegistries.BLOCK.getValue(rl);
        if (block == Blocks.AIR) {
            LOGGER.warn("[bbox] invalid throughput marker block id '{}' for {}, ignoring", id, unit);
            return;
        }
        map.put(block, unit);
    }

    private ThroughputTracker() {}
}
