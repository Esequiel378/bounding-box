package com.bbox.client.overlay;

import com.bbox.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * Renders a wireframe sphere (default 128-block mob despawn range) centered on the
 * player, or pinned to a locked position. Geometry is precomputed in local sphere
 * space and only rebuilt when radius/segments change — per frame is pure emission.
 */
public final class SpawnSphereRenderer {

    private static boolean locked = true;          // locked (static) by default
    private static Vec3 lockedCenter = null;        // captured lazily on first render / on lock

    private static float[] segs;          // 6 floats per segment, local space (already scaled to radius)
    private static int builtRadius = -1;
    private static int builtSegments = -1;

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
        int radius = Config.SPHERE_RADIUS.get();
        int segCount = Config.SPHERE_SEGMENTS.get();
        if (segs == null || radius != builtRadius || segCount != builtSegments) {
            rebuild(radius, segCount);
        }
        int color = Config.SPHERE_COLOR.get();
        PoseStack.Pose p = pose.last();
        double ox = center.x - cam.x;
        double oy = center.y - cam.y;
        double oz = center.z - cam.z;
        float[] s = segs;
        for (int i = 0; i + 5 < s.length; i += 6) {
            RenderUtil.addLine(lines, p,
                    (float) (s[i] + ox), (float) (s[i + 1] + oy), (float) (s[i + 2] + oz),
                    (float) (s[i + 3] + ox), (float) (s[i + 4] + oy), (float) (s[i + 5] + oz),
                    color, 1.0f);
        }
    }

    private static void rebuild(int radius, int segCount) {
        List<float[]> pts = new ArrayList<>();
        int lon = Math.max(8, segCount);
        int rings = Math.max(2, segCount / 2);

        // Latitude rings (parallels).
        for (int i = 1; i <= rings; i++) {
            double theta = Math.PI * i / (rings + 1);
            double ry = Math.cos(theta) * radius;
            double rr = Math.sin(theta) * radius;
            for (int j = 0; j < lon; j++) {
                double a = 2 * Math.PI * j / lon;
                double b = 2 * Math.PI * (j + 1) / lon;
                pts.add(new float[]{
                        (float) (Math.cos(a) * rr), (float) ry, (float) (Math.sin(a) * rr),
                        (float) (Math.cos(b) * rr), (float) ry, (float) (Math.sin(b) * rr)});
            }
        }

        // Longitude meridians (pole-to-pole arcs).
        int meridians = Math.max(4, segCount / 4);
        int vsteps = Math.max(8, segCount);
        for (int m = 0; m < meridians; m++) {
            double phi = 2 * Math.PI * m / meridians;
            double cphi = Math.cos(phi);
            double sphi = Math.sin(phi);
            for (int k = 0; k < vsteps; k++) {
                double t1 = Math.PI * k / vsteps;
                double t2 = Math.PI * (k + 1) / vsteps;
                double y1 = Math.cos(t1) * radius, r1 = Math.sin(t1) * radius;
                double y2 = Math.cos(t2) * radius, r2 = Math.sin(t2) * radius;
                pts.add(new float[]{
                        (float) (cphi * r1), (float) y1, (float) (sphi * r1),
                        (float) (cphi * r2), (float) y2, (float) (sphi * r2)});
            }
        }

        float[] flat = new float[pts.size() * 6];
        for (int i = 0; i < pts.size(); i++) {
            System.arraycopy(pts.get(i), 0, flat, i * 6, 6);
        }
        segs = flat;
        builtRadius = radius;
        builtSegments = segCount;
    }

    private SpawnSphereRenderer() {}
}
