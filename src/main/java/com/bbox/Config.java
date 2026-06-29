package com.bbox;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Two configs:
 *  - SERVER: how/what the server scans (per-world).
 *  - CLIENT: how the local player displays boxes + labels.
 *
 * Colors are 0xAARRGGBB.
 */
public final class Config {

    /** How much detail to draw — applied independently to outlines and labels. */
    public enum Detail {
        /** Nothing. */
        OFF,
        /** Only the outer structure box/name. */
        STRUCTURES,
        /** Structure + named room pieces, but skip generic "jigsaw" connectors. */
        ROOMS,
        /** Every piece, including jigsaw connectors. */
        ALL
    }

    // --- SERVER ---
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec.IntValue SCAN_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue MAX_SCAN_RADIUS;

    // --- CLIENT ---
    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.IntValue MAIN_COLOR;
    public static final ModConfigSpec.IntValue PIECE_COLOR;
    public static final ModConfigSpec.EnumValue<Detail> OUTLINE_MODE;
    public static final ModConfigSpec.EnumValue<Detail> LABEL_MODE;

    static {
        ModConfigSpec.Builder s = new ModConfigSpec.Builder();
        SCAN_INTERVAL_TICKS = s
                .comment("How often (in ticks) the server rescans for nearby structures. 20 = once per second.")
                .defineInRange("scanIntervalTicks", 20, 5, 200);
        MAX_SCAN_RADIUS = s
                .comment("Max horizontal scan radius in chunks around each player.",
                        "Lower = fewer boxes and much better FPS. Capped by the server view distance.")
                .defineInRange("maxScanRadiusChunks", 8, 1, 32);
        SERVER_SPEC = s.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        MAIN_COLOR = c
                .comment("Color of the outer structure box (0xAARRGGBB). Default: orange.")
                .defineInRange("mainColor", 0xFFFFA500, Integer.MIN_VALUE, Integer.MAX_VALUE);
        PIECE_COLOR = c
                .comment("Color of the inner piece boxes (0xAARRGGBB). Default: cyan.")
                .defineInRange("pieceColor", 0xFF40C0FF, Integer.MIN_VALUE, Integer.MAX_VALUE);
        OUTLINE_MODE = c
                .comment("Which box outlines to draw:",
                        "  OFF        = no boxes",
                        "  STRUCTURES = only the outer structure box",
                        "  ROOMS      = structure + named rooms (hides 'jigsaw' connectors)",
                        "  ALL        = every piece, including jigsaw connectors")
                .defineEnum("outlineMode", Detail.ALL);
        LABEL_MODE = c
                .comment("Which labels to draw:",
                        "  OFF        = no labels",
                        "  STRUCTURES = only the structure name",
                        "  ROOMS      = structure + named rooms (hides 'jigsaw' connectors)",
                        "  ALL        = every piece, including jigsaw connectors")
                .defineEnum("labelMode", Detail.ROOMS);
        CLIENT_SPEC = c.build();
    }

    private Config() {}
}
