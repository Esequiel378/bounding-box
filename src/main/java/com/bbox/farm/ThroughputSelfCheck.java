package com.bbox.farm;

/**
 * Pure-core self-check for {@link ThroughputCounter} — no Minecraft runtime.
 * Feeds a synthetic timestamped insert sequence and asserts the rolling rate,
 * unit normalization, cumulative total, reset, and projection.
 *
 * <p>Runnable standalone (the {@code farm} package has no MC/Mixin imports):
 * {@code javac -d /tmp/out src/main/java/com/bbox/farm/*.java && java -cp /tmp/out com.bbox.farm.ThroughputSelfCheck}
 *
 * <p>ponytail: one {@code main}-based check instead of pulling in a test
 * framework the repo doesn't otherwise use. Promote to JUnit if the core grows.
 */
public final class ThroughputSelfCheck {

    private static final double EPS = 1.0e-6;

    public static void main(String[] args) {
        long window = 60_000L; // 60s window
        ThroughputCounter c = new ThroughputCounter(window, 0L);

        // 60 items, one per second, at t = 1s..60s.
        for (int s = 1; s <= 60; s++) {
            c.record(s * 1000L);
        }
        long now = 60_000L;

        assertClose("full-window rate/s", 1.0, c.ratePerSecond(now));
        assertClose("rate items/min", 60.0, c.rate(now, Unit.MINUTE));
        assertClose("rate items/h", 3600.0, c.rate(now, Unit.HOUR));
        assertClose("rate items/s unit", 1.0, c.rate(now, Unit.SECOND));
        assertEq("cumulative", 60, c.cumulative());
        assertClose("projection /hr", 3600.0, c.rate(now, Unit.HOUR));
        assertClose("projection /session", 60.0, c.projectedOver(now, c.elapsedMillis(now)));

        // Right-click reset zeroes the session total but keeps the live window.
        c.resetCumulative();
        assertEq("cumulative after reset", 0, c.cumulative());
        assertClose("rate unaffected by reset", 1.0, c.ratePerSecond(now));

        // Advance 60s with no new inserts: only the last event stays in-window.
        long later = 120_000L;
        assertClose("decayed rate/s", 1.0 / 60.0, c.ratePerSecond(later));

        // A single fresh insert must not spike: floor the span at 1s.
        ThroughputCounter fresh = new ThroughputCounter(window, 0L);
        fresh.record(500L);
        assertClose("first-item no-spike", 1.0, fresh.ratePerSecond(500L));

        // Idle window empties out to zero.
        assertClose("empty window rate", 0.0, fresh.ratePerSecond(500_000L));

        System.out.println("ThroughputSelfCheck: OK");
    }

    private static void assertClose(String what, double expected, double actual) {
        if (Math.abs(expected - actual) > EPS) {
            throw new AssertionError(what + ": expected " + expected + " got " + actual);
        }
    }

    private static void assertEq(String what, long expected, long actual) {
        if (expected != actual) {
            throw new AssertionError(what + ": expected " + expected + " got " + actual);
        }
    }

    private ThroughputSelfCheck() {}
}
