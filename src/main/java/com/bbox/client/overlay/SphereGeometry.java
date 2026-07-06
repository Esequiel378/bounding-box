package com.bbox.client.overlay;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cached wireframe-sphere geometry — segment endpoints in local space (already
 * scaled to radius). Shared by the player spawn sphere and spawner activation
 * spheres. Only touched from the render thread, so a plain HashMap cache is fine.
 */
public final class SphereGeometry {

    private static final Map<Long, float[]> CACHE = new HashMap<>();

    /** Flat float[] of 6 floats per line segment (x1,y1,z1,x2,y2,z2), centered at origin. */
    public static float[] get(int radius, int segments) {
        long key = (((long) radius) << 20) ^ (segments & 0xFFFFFL);
        return CACHE.computeIfAbsent(key, k -> build(radius, segments));
    }

    /** Emit a cached sphere as camera-relative line segments centered at the given offset. */
    public static void render(PoseStack pose, VertexConsumer lines,
                              double ox, double oy, double oz, float[] segs, int color) {
        PoseStack.Pose p = pose.last();
        for (int i = 0; i + 5 < segs.length; i += 6) {
            RenderUtil.addLine(lines, p,
                    (float) (segs[i] + ox), (float) (segs[i + 1] + oy), (float) (segs[i + 2] + oz),
                    (float) (segs[i + 3] + ox), (float) (segs[i + 4] + oy), (float) (segs[i + 5] + oz),
                    color, 1.0f);
        }
    }

    private static float[] build(int radius, int segments) {
        List<float[]> pts = new ArrayList<>();
        int lon = Math.max(8, segments);
        int rings = Math.max(2, segments / 2);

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
        int meridians = Math.max(4, segments / 4);
        int vsteps = Math.max(8, segments);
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
        return flat;
    }

    private SphereGeometry() {}
}
