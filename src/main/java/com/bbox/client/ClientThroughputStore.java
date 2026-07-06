package com.bbox.client;

import com.bbox.net.ThroughputPayload;
import java.util.List;

/** Client-only. Holds the most recent set of throughput taps received from the server. */
public final class ClientThroughputStore {

    private static volatile List<ThroughputPayload.Tap> taps = List.of();

    public static void accept(List<ThroughputPayload.Tap> incoming) {
        taps = List.copyOf(incoming);
    }

    public static List<ThroughputPayload.Tap> snapshot() {
        return taps;
    }

    public static void clear() {
        taps = List.of();
    }

    private ClientThroughputStore() {}
}
