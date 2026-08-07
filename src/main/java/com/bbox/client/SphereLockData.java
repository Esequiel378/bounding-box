package com.bbox.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Tiny persistence for the spawn-sphere lock state (locked flag + locked center), so the
 * pinned position survives between sessions instead of resetting on every login. Stored as a
 * small JSON file in the config directory to keep it out of the config GUI.
 */
public final class SphereLockData {

    public record Saved(boolean locked, boolean hasCenter, double x, double y, double z) {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File FILE =
            new File(FMLPaths.CONFIGDIR.get().toFile(), "bbox-sphere-lock.json");

    public static Saved load() {
        try {
            if (!FILE.exists()) {
                return null;
            }
            String json = Files.readString(FILE.toPath());
            return GSON.fromJson(json, Saved.class);
        } catch (Exception e) {
            return null; // corrupt/missing — fall back to defaults
        }
    }

    public static void save(boolean locked, Vec3 center) {
        Saved data = center == null
                ? new Saved(locked, false, 0, 0, 0)
                : new Saved(locked, true, center.x, center.y, center.z);
        try {
            Files.writeString(FILE.toPath(), GSON.toJson(data));
        } catch (IOException ignored) {
            // best-effort; not fatal if we can't persist
        }
    }

    private SphereLockData() {}
}
