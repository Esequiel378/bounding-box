package com.bbox;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Two configs:
 *  - SERVER: how/what the server scans (per-world).
 *  - CLIENT: how the local player displays each overlay (boxes, spawn sphere, light).
 *
 * Colors are 0xAARRGGBB.
 */
public final class Config {

    /** How much detail to draw — applied independently to outlines and labels. */
    public enum Detail {
        OFF,
        STRUCTURES,
        ROOMS,
        ALL
    }

    /** How the spawn sphere is drawn. */
    public enum SphereStyle {
        /** Smooth wireframe (latitude rings + meridians). Cheap, shows the shape. */
        LINES,
        /** Outlines the actual blocks on the boundary, so you can see exactly which
         *  block is in range and which is out. Only drawn near the camera. */
        BLOCKS,
        /** Both: the wireframe gives you the overall shape from anywhere, and the block
         *  shell fades in for exact in/out once you get near the boundary. */
        BOTH
    }

    private static final int MIN = Integer.MIN_VALUE;
    private static final int MAX = Integer.MAX_VALUE;

    // --- SERVER ---
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec.IntValue SCAN_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue MAX_SCAN_RADIUS;

    // --- CLIENT ---
    public static final ModConfigSpec CLIENT_SPEC;
    // structureBoxes
    public static final ModConfigSpec.BooleanValue BOXES_ENABLED;
    public static final ModConfigSpec.IntValue MAIN_COLOR;
    public static final ModConfigSpec.IntValue PIECE_COLOR;
    public static final ModConfigSpec.EnumValue<Detail> OUTLINE_MODE;
    public static final ModConfigSpec.EnumValue<Detail> LABEL_MODE;
    // spawnSphere
    public static final ModConfigSpec.BooleanValue SPHERE_ENABLED;
    public static final ModConfigSpec.BooleanValue SPHERE_EASY_PLACE;
    public static final ModConfigSpec.IntValue SPHERE_RADIUS;
    public static final ModConfigSpec.EnumValue<SphereStyle> SPHERE_STYLE;
    public static final ModConfigSpec.IntValue SPHERE_SEGMENTS;
    public static final ModConfigSpec.IntValue SPHERE_BLOCK_DISTANCE;
    public static final ModConfigSpec.IntValue SPHERE_COLOR;
    // lightOverlay
    public static final ModConfigSpec.BooleanValue LIGHT_ENABLED;
    public static final ModConfigSpec.IntValue LIGHT_RADIUS;
    public static final ModConfigSpec.IntValue LIGHT_THRESHOLD;
    public static final ModConfigSpec.IntValue LIGHT_RESCAN_TICKS;
    public static final ModConfigSpec.BooleanValue LIGHT_SHOW_NUMBERS;
    public static final ModConfigSpec.IntValue LIGHT_COLOR_ALWAYS;
    public static final ModConfigSpec.IntValue LIGHT_COLOR_NIGHT;
    public static final ModConfigSpec.IntValue LIGHT_COLOR_SAFE;
    // spawner
    public static final ModConfigSpec.BooleanValue SPAWNER_ENABLED;
    public static final ModConfigSpec.BooleanValue SPAWNER_SHOW_BOX;
    public static final ModConfigSpec.BooleanValue SPAWNER_SHOW_SPHERE;
    public static final ModConfigSpec.IntValue SPAWNER_SCAN_RADIUS;
    public static final ModConfigSpec.IntValue SPAWNER_BOX_COLOR;
    public static final ModConfigSpec.IntValue SPAWNER_SPHERE_COLOR;
    public static final ModConfigSpec.IntValue SPAWNER_SPHERE_SEGMENTS;
    // beacon
    public static final ModConfigSpec.BooleanValue BEACON_ENABLED;
    public static final ModConfigSpec.IntValue BEACON_SCAN_RADIUS;
    public static final ModConfigSpec.IntValue BEACON_COLOR;
    public static final ModConfigSpec.BooleanValue BEACON_FULL_COLUMN;
    public static final ModConfigSpec.IntValue BEACON_GRID_SPACING;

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

        c.push("structureBoxes");
        BOXES_ENABLED = c.comment("Master toggle for the structure-box overlay (keybind: B).")
                .define("enabled", true);
        MAIN_COLOR = c.comment("Color of the outer structure box (0xAARRGGBB). Default: orange.")
                .defineInRange("mainColor", 0xFFFFA500, MIN, MAX);
        PIECE_COLOR = c.comment("Color of the inner piece boxes (0xAARRGGBB). Default: cyan.")
                .defineInRange("pieceColor", 0xFF40C0FF, MIN, MAX);
        OUTLINE_MODE = c.comment("Which box outlines to draw: OFF, STRUCTURES, ROOMS (hides 'jigsaw' connectors), ALL.")
                .defineEnum("outlineMode", Detail.ALL);
        LABEL_MODE = c.comment("Which labels to draw: OFF, STRUCTURES, ROOMS (hides 'jigsaw' connectors), ALL.")
                .defineEnum("labelMode", Detail.ROOMS);
        c.pop();

        c.push("spawnSphere");
        SPHERE_ENABLED = c.comment("Toggle the spawn/despawn-range sphere overlay (keybind: K; lock center: ]).")
                .define("enabled", false);
        SPHERE_EASY_PLACE = c.comment("Easy place: when on, hold right-click to place the held block onto the",
                        "sphere's block shell you're looking at (Litematica-style). Toggle: V.",
                        "Right-click is unaffected when you're not aiming at the shell.")
                .define("easyPlace", false);
        SPHERE_RADIUS = c.comment("Sphere radius in blocks. 128 = vanilla mob despawn range.")
                .defineInRange("radius", 128, 8, 256);
        SPHERE_STYLE = c.comment("How to draw the sphere:",
                        "  LINES  = smooth wireframe (cheap, shows the overall shape).",
                        "  BLOCKS = outlines the actual blocks on the boundary, so you can see",
                        "           exactly which block is in range and which is out. Only the",
                        "           part near you is drawn (see blockDrawDistance), so you will",
                        "           see nothing until you walk out to the boundary.",
                        "  BOTH   = wireframe for the overall shape from anywhere, plus the block",
                        "           shell once you get close. Recommended if BLOCKS feels invisible.")
                .defineEnum("style", SphereStyle.LINES);
        SPHERE_SEGMENTS = c.comment("LINES style only: wireframe density (higher = smoother sphere, more lines).")
                .defineInRange("segments", 48, 8, 128);
        SPHERE_BLOCK_DISTANCE = c.comment("BLOCKS style only: how far from you (in blocks) to draw the block shell.",
                        "The full 128-radius shell is ~200k blocks, so only the nearby patch is drawn.",
                        "Higher = see more of the boundary at once, but costs more FPS.")
                .defineInRange("blockDrawDistance", 24, 4, 64);
        SPHERE_COLOR = c.comment("Sphere line color (0xAARRGGBB). Default: cyan.")
                .defineInRange("color", 0xFF00FFFF, MIN, MAX);
        c.pop();

        c.push("lightOverlay");
        LIGHT_ENABLED = c.comment("Toggle the spawnable-block light overlay (keybind: F7).")
                .define("enabled", false);
        LIGHT_RADIUS = c.comment("Horizontal scan radius in blocks around you. Lower = better FPS.")
                .defineInRange("scanRadius", 24, 4, 64);
        LIGHT_THRESHOLD = c.comment("Block-light level at or below which mobs can spawn. 0 = 1.18+ mechanics.")
                .defineInRange("spawnThreshold", 0, 0, 15);
        LIGHT_RESCAN_TICKS = c.comment("Max ticks between rescans while standing still (also rescans when you move a block).")
                .defineInRange("rescanTicks", 20, 5, 200);
        LIGHT_SHOW_NUMBERS = c.comment("false = colored cross markers (cheap); true = numeric light values (text).")
                .define("showNumbers", false);
        LIGHT_COLOR_ALWAYS = c.comment("Color for blocks where mobs spawn any time (0xAARRGGBB). Default: red.")
                .defineInRange("colorAlways", 0xFFFF0000, MIN, MAX);
        LIGHT_COLOR_NIGHT = c.comment("Color for blocks where mobs spawn only at night (0xAARRGGBB). Default: yellow.")
                .defineInRange("colorNight", 0xFFFFFF00, MIN, MAX);
        LIGHT_COLOR_SAFE = c.comment("Numbers mode only: color for lit/safe surfaces where mobs can't spawn. Default: green.")
                .defineInRange("colorSafe", 0xFF00FF00, MIN, MAX);
        c.pop();

        c.push("spawner");
        SPAWNER_ENABLED = c.comment("Toggle the mob-spawner overlay (spawn box + activation range). Client-side.")
                .define("enabled", false);
        SPAWNER_SHOW_BOX = c.comment("Draw the spawn-area box (where mobs appear: +-4 blocks horizontally, +-1 vertically).")
                .define("showSpawnBox", true);
        SPAWNER_SHOW_SPHERE = c.comment("Draw the player-activation range sphere (16 blocks — the spawner only runs inside it).")
                .define("showActivationSphere", true);
        SPAWNER_SCAN_RADIUS = c.comment("How far (in chunks) to look for spawners around you.")
                .defineInRange("scanRadiusChunks", 6, 1, 16);
        SPAWNER_BOX_COLOR = c.comment("Spawn-area box color (0xAARRGGBB). Default: red.")
                .defineInRange("boxColor", 0xFFFF4040, MIN, MAX);
        SPAWNER_SPHERE_COLOR = c.comment("Activation-range sphere color (0xAARRGGBB). Default: purple.")
                .defineInRange("sphereColor", 0xFFB040FF, MIN, MAX);
        SPAWNER_SPHERE_SEGMENTS = c.comment("Activation-sphere wireframe density.")
                .defineInRange("sphereSegments", 32, 8, 128);
        c.pop();

        c.push("beacon");
        BEACON_ENABLED = c.comment("Toggle the beacon area-of-effect overlay (keybind: G). Client-side.")
                .define("enabled", false);
        BEACON_SCAN_RADIUS = c.comment("How far (in chunks) to look for beacons around you.")
                .defineInRange("scanRadiusChunks", 6, 1, 16);
        BEACON_COLOR = c.comment("Beacon area-of-effect box color (0xAARRGGBB). Default: pale cyan.")
                .defineInRange("beaconColor", 0xFF80F0FF, MIN, MAX);
        BEACON_FULL_COLUMN = c.comment("true = draw the true effect column (up to the world ceiling, as the game applies it).",
                        "false = draw a compact +-range cube around the beacon (easier to read the footprint).")
                .define("fullColumn", true);
        BEACON_GRID_SPACING = c.comment("Spacing (in blocks) of the grid drawn on the boundary walls, F3+G style.",
                        "Lower = denser grid (easier to gauge distance, more lines). 1 = every block.")
                .defineInRange("gridSpacing", 10, 1, 16);
        c.pop();

        CLIENT_SPEC = c.build();
    }

    private Config() {}
}
