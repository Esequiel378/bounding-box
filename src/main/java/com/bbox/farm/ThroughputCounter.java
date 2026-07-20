package com.bbox.farm;

import java.util.ArrayDeque;

/**
 * Rolling-window + cumulative throughput counter for a single marked hopper.
 *
 * <p>Loader-agnostic: no Minecraft or Mixin imports, so it lifts unchanged into
 * a future {@code common} module. All time is passed in as epoch millis, keeping
 * the logic deterministic and testable ({@link ThroughputSelfCheck}).
 */
public final class ThroughputCounter {

    // ponytail: one timestamp per item over the window. A vanilla hopper ejects
    // at most ~2.5 items/s, so a 5-min window holds well under 1k entries.
    // Switch to per-second buckets only if a transfer path pushes far higher.
    private final ArrayDeque<Long> events = new ArrayDeque<>();
    private final long windowMillis;
    private final long placedAtMillis;
    private long cumulative;

    public ThroughputCounter(long windowMillis, long placedAtMillis) {
        this.windowMillis = windowMillis;
        this.placedAtMillis = placedAtMillis;
    }

    /** Records one transferred item at {@code nowMillis}. */
    public void record(long nowMillis) {
        cumulative++;
        events.addLast(nowMillis);
        prune(nowMillis);
    }

    public long cumulative() {
        return cumulative;
    }

    /** Right-click reset: zero the session total, keep the live window. */
    public void resetCumulative() {
        cumulative = 0;
    }

    public double ratePerSecond(long nowMillis) {
        prune(nowMillis);
        if (events.isEmpty()) {
            return 0.0;
        }
        // Divide by the elapsed span (capped at the window) so a freshly placed
        // marker isn't read against a full window it hasn't lived through.
        // Floor at 1s so the very first item can't spike to a huge rate.
        double spanSec = Math.max(1.0, Math.min(windowMillis, nowMillis - placedAtMillis) / 1000.0);
        return events.size() / spanSec;
    }

    /** Rolling rate expressed in the marker's unit. */
    public double rate(long nowMillis, Unit unit) {
        return unit.fromPerSecond(ratePerSecond(nowMillis));
    }

    /** What the current rolling rate would yield over {@code spanMillis}. */
    public double projectedOver(long nowMillis, long spanMillis) {
        return ratePerSecond(nowMillis) * (spanMillis / 1000.0);
    }

    public long elapsedMillis(long nowMillis) {
        return nowMillis - placedAtMillis;
    }

    private void prune(long nowMillis) {
        long cutoff = nowMillis - windowMillis;
        while (!events.isEmpty() && events.peekFirst() < cutoff) {
            events.removeFirst();
        }
    }
}
