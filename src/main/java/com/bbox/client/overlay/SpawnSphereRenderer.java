package com.bbox.client.overlay;

import com.bbox.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

/**
 * Renders a wireframe sphere (default 128-block mob despawn range) centered on the
 * player, or pinned to a locked position. Geometry is cached by {@link SphereGeometry}.
 */
public final class SpawnSphereRenderer {

    private static boolean locked = true;          // locked (static) by default
    private static Vec3 lockedCenter = null;        // captured lazily on first render / on lock

    public static void toggleLock(Vec3 playerPos) {
        locked = !locked;
        if (locked) {
            lockedCenter = playerPos;
        }
        VoxelSphereGeometry.invalidate();
    }

    public static boolean isLocked() {
        return locked;
    }

    public static Vec3 centerFor(Vec3 playerPos) {
        if (locked) {
            if (lockedCenter == null) {
                lockedCenter = playerPos; // first time the sphere shows, pin it here
            }
            return lockedCenter;
        }
        return playerPos;
    }

    public static void render(PoseStack pose, VertexConsumer lines, Vec3 cam, Vec3 center) {
        int radius = Config.SPHERE_RADIUS.get();
        int color = Config.SPHERE_COLOR.get();
        Config.SphereStyle style = Config.SPHERE_STYLE.get();

        // Wireframe: the overall shape, visible from any distance.
        if (style != Config.SphereStyle.BLOCKS) {
            float[] segs = SphereGeometry.get(radius, Config.SPHERE_SEGMENTS.get());
            SphereGeometry.render(pose, lines,
                    center.x - cam.x, center.y - cam.y, center.z - cam.z,
                    segs, color);
        }

        // Block shell: exact in/out, but only the patch near the camera.
        if (style != Config.SphereStyle.LINES) {
            VoxelSphereGeometry.render(pose, lines, cam, center,
                    radius, Config.SPHERE_BLOCK_DISTANCE.get(), color);
        }
    }

    private SpawnSphereRenderer() {}
}
