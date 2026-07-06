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
        float[] segs = SphereGeometry.get(Config.SPHERE_RADIUS.get(), Config.SPHERE_SEGMENTS.get());
        SphereGeometry.render(pose, lines,
                center.x - cam.x, center.y - cam.y, center.z - cam.z,
                segs, Config.SPHERE_COLOR.get());
    }

    private SpawnSphereRenderer() {}
}
