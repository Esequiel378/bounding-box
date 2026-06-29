package com.bbox.client;

import com.bbox.net.StructureBoxesPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client-only. Receives structure boxes and stores them for rendering. */
public final class ClientPayloadHandler {

    public static void handle(StructureBoxesPayload payload, IPayloadContext context) {
        // enqueueWork hops from the network thread to the client main thread.
        context.enqueueWork(() -> ClientBoxStore.accept(payload.boxes()));
    }

    private ClientPayloadHandler() {}
}
