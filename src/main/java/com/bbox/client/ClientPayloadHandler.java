package com.bbox.client;

import com.bbox.net.StructureBoxesPayload;
import com.bbox.net.ThroughputPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client-only. Receives server payloads and stores them for rendering. */
public final class ClientPayloadHandler {

    public static void handle(StructureBoxesPayload payload, IPayloadContext context) {
        // enqueueWork hops from the network thread to the client main thread.
        context.enqueueWork(() -> ClientBoxStore.accept(payload.boxes()));
    }

    public static void handleThroughput(ThroughputPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientThroughputStore.accept(payload.taps()));
    }

    private ClientPayloadHandler() {}
}
