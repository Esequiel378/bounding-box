package com.bbox.server;

import com.bbox.BoundingBoxMod;
import com.bbox.Config;
import com.bbox.farm.ThroughputCounter;
import com.bbox.farm.Unit;
import com.bbox.net.ThroughputPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-side glue for the throughput counter: push tick, reset-on-break, right-click report. */
@EventBusSubscriber(modid = BoundingBoxMod.MODID)
public final class ThroughputEvents {

    private static int counter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++counter < Config.SCAN_INTERVAL_TICKS.get()) {
            return;
        }
        counter = 0;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!player.connection.hasChannel(ThroughputPayload.TYPE)) {
                continue;
            }
            PacketDistributor.sendToPlayer(player,
                    new ThroughputPayload(ThroughputTracker.snapshot(player.level())));
        }
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        Level level = event.getPlayer().level();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (ThroughputTracker.unitFor(event.getState().getBlock()) != null) {
            ThroughputTracker.removeAtMarker(serverLevel, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos markerPos = event.getPos();
        Unit unit = ThroughputTracker.unitFor(level.getBlockState(markerPos).getBlock());
        if (unit == null) {
            return;
        }
        // Deliberate reset gesture: don't also place a held block against the
        // marker. Cancel on both logical sides so the client doesn't mis-predict.
        event.setCanceled(true);
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ThroughputCounter c = ThroughputTracker.counterAtMarker(serverLevel, markerPos);
        if (c == null) {
            player.sendSystemMessage(Component.literal("[bbox] no throughput yet at this tap"));
            return;
        }
        long now = serverLevel.getGameTime() * 50L;
        long total = c.cumulative();
        long elapsed = c.elapsedMillis(now);
        player.sendSystemMessage(Component.literal(String.format(
                "[bbox] %s: %d items in %s | now %s %s | proj %s/h, %s/session",
                unit.suffix(), total, duration(elapsed),
                fmt(c.rate(now, unit)), unit.suffix(),
                fmt(c.rate(now, Unit.HOUR)), fmt(c.projectedOver(now, elapsed)))));
        c.resetCumulative();
    }

    private static String fmt(double v) {
        return v >= 100 ? String.format("%.0f", v) : String.format("%.1f", v);
    }

    private static String duration(long millis) {
        long s = millis / 1000;
        return s >= 60 ? (s / 60) + "m" + (s % 60) + "s" : s + "s";
    }

    private ThroughputEvents() {}
}
