package com.bbox.farm;

/**
 * Display unit for a throughput marker. Loader-agnostic (no MC imports): the
 * marker block type selects the unit, and the rolling rate (always computed in
 * items/second) is normalized to it for display.
 */
public enum Unit {
    SECOND("items/s", 1.0),
    MINUTE("items/min", 60.0),
    HOUR("items/h", 3600.0);

    private final String suffix;
    private final double secondsPerUnit;

    Unit(String suffix, double secondsPerUnit) {
        this.suffix = suffix;
        this.secondsPerUnit = secondsPerUnit;
    }

    public String suffix() {
        return suffix;
    }

    /** items/second → items/this-unit. */
    public double fromPerSecond(double perSecond) {
        return perSecond * secondsPerUnit;
    }
}
