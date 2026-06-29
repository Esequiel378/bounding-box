package com.bbox.client;

import com.bbox.net.StructureBoxesPayload;
import java.util.List;

/** Client-only. Holds the most recent set of boxes plus the visibility toggle. */
public final class ClientBoxStore {

    private static volatile List<StructureBoxesPayload.Box> boxes = List.of();
    private static volatile boolean visible = true;

    public static void accept(List<StructureBoxesPayload.Box> incoming) {
        boxes = List.copyOf(incoming);
    }

    public static List<StructureBoxesPayload.Box> snapshot() {
        return boxes;
    }

    public static void clear() {
        boxes = List.of();
    }

    public static boolean isVisible() {
        return visible;
    }

    public static void toggle() {
        visible = !visible;
    }

    private ClientBoxStore() {}
}
