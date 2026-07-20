package com.bbox.client.overlay;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Block-accurate ("voxel") sphere shell.
 *
 * <p>Where {@link SphereGeometry} draws a smooth wireframe, this outlines the actual
 * Minecraft blocks sitting on the sphere boundary, so you can tell exactly which block
 * is inside the radius and which is outside.
 *
 * <p>A block counts as <em>inside</em> when its center is within the radius. A block is
 * part of the shell when it is inside and at least one of its six neighbours is outside;
 * for each such neighbour the shared face is outlined.
 *
 * <p>The full shell at r=128 is ~200k blocks, which is far too much to emit every frame,
 * so only the part within {@code drawDistance} of the camera is built. The sphere center
 * is snapped to the block grid and the result cached, so geometry is rebuilt only when
 * the camera (or center) crosses into a new block rather than every frame.
 */
public final class VoxelSphereGeometry {

    private static final float[] EMPTY = new float[0];

    // Single-entry cache: the shell only depends on these.
    private static int kCenterX = Integer.MIN_VALUE, kCenterY, kCenterZ;
    private static int kCamX, kCamY, kCamZ, kRadius, kDist;
    private static float[] cached = EMPTY;

    /**
     * Draws the block-accurate shell. The center is snapped to the containing block so
     * that walking around (unlocked sphere) doesn't rebuild the geometry every frame.
     */
    public static void render(PoseStack pose, VertexConsumer lines, Vec3 cam, Vec3 center,
                              int radius, int drawDistance, int color) {
        int sx = Mth.floor(center.x);
        int sy = Mth.floor(center.y);
        int sz = Mth.floor(center.z);
        int camX = Mth.floor(cam.x);
        int camY = Mth.floor(cam.y);
        int camZ = Mth.floor(cam.z);

        if (sx != kCenterX || sy != kCenterY || sz != kCenterZ
                || camX != kCamX || camY != kCamY || camZ != kCamZ
                || radius != kRadius || drawDistance != kDist) {
            kCenterX = sx; kCenterY = sy; kCenterZ = sz;
            kCamX = camX; kCamY = camY; kCamZ = camZ;
            kRadius = radius; kDist = drawDistance;
            cached = build(sx, sy, sz, radius, drawDistance, camX, camY, camZ);
        }

        // Segments are stored relative to the snapped center, so offset by that.
        SphereGeometry.render(pose, lines,
                (sx + 0.5) - cam.x, (sy + 0.5) - cam.y, (sz + 0.5) - cam.z,
                cached, color);
    }

    /** Invalidate the cache (e.g. when the sphere center is re-locked). */
    public static void invalidate() {
        kCenterX = Integer.MIN_VALUE;
        cached = EMPTY;
    }

    private static float[] build(int scx, int scy, int scz, int radius, int dist,
                                 int camX, int camY, int camZ) {
        double r2 = (double) radius * radius;
        // A cell can only have an outside neighbour if it sits within 1 block of the
        // surface, so skip anything deeper than that (cheap early reject).
        double inner = Math.max(0.0, radius - 1.5);
        double innerSq = inner * inner;
        double distSq = (double) dist * dist;

        float[] buf = new float[4096];
        int n = 0;

        for (int x = camX - dist; x <= camX + dist; x++) {
            double dx = (x + 0.5) - (scx + 0.5);
            double cdx = (x + 0.5) - (camX + 0.5);
            for (int z = camZ - dist; z <= camZ + dist; z++) {
                double dz = (z + 0.5) - (scz + 0.5);
                double cdz = (z + 0.5) - (camZ + 0.5);
                for (int y = camY - dist; y <= camY + dist; y++) {
                    double dy = (y + 0.5) - (scy + 0.5);

                    double d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 > r2 || d2 < innerSq) {
                        continue; // outside the sphere, or too deep inside to be shell
                    }
                    double cdy = (y + 0.5) - (camY + 0.5);
                    if (cdx * cdx + cdy * cdy + cdz * cdz > distSq) {
                        continue; // outside the camera draw radius (round patch, not cube)
                    }

                    if (n + 144 > buf.length) { // headroom for a full 6-face cell
                        buf = Arrays.copyOf(buf, buf.length * 2);
                    }

                    // Local block coords relative to the snapped center, for emission.
                    float lx = (float) (x - scx) - 0.5f;
                    float ly = (float) (y - scy) - 0.5f;
                    float lz = (float) (z - scz) - 0.5f;

                    if (outside(dx + 1, dy, dz, r2)) n = faceX(buf, n, lx + 1, ly, lz);
                    if (outside(dx - 1, dy, dz, r2)) n = faceX(buf, n, lx, ly, lz);
                    if (outside(dx, dy + 1, dz, r2)) n = faceY(buf, n, lx, ly + 1, lz);
                    if (outside(dx, dy - 1, dz, r2)) n = faceY(buf, n, lx, ly, lz);
                    if (outside(dx, dy, dz + 1, r2)) n = faceZ(buf, n, lx, ly, lz + 1);
                    if (outside(dx, dy, dz - 1, r2)) n = faceZ(buf, n, lx, ly, lz);
                }
            }
        }
        return Arrays.copyOf(buf, n);
    }

    private static boolean outside(double dx, double dy, double dz, double r2) {
        return dx * dx + dy * dy + dz * dz > r2;
    }

    // --- face outlines: 4 edges each, as (x1,y1,z1,x2,y2,z2) segments ---

    private static int faceX(float[] b, int n, float x, float y, float z) {
        n = seg(b, n, x, y, z, x, y + 1, z);
        n = seg(b, n, x, y + 1, z, x, y + 1, z + 1);
        n = seg(b, n, x, y + 1, z + 1, x, y, z + 1);
        return seg(b, n, x, y, z + 1, x, y, z);
    }

    private static int faceY(float[] b, int n, float x, float y, float z) {
        n = seg(b, n, x, y, z, x + 1, y, z);
        n = seg(b, n, x + 1, y, z, x + 1, y, z + 1);
        n = seg(b, n, x + 1, y, z + 1, x, y, z + 1);
        return seg(b, n, x, y, z + 1, x, y, z);
    }

    private static int faceZ(float[] b, int n, float x, float y, float z) {
        n = seg(b, n, x, y, z, x + 1, y, z);
        n = seg(b, n, x + 1, y, z, x + 1, y + 1, z);
        n = seg(b, n, x + 1, y + 1, z, x, y + 1, z);
        return seg(b, n, x, y + 1, z, x, y, z);
    }

    private static int seg(float[] b, int n,
                           float x1, float y1, float z1, float x2, float y2, float z2) {
        b[n] = x1; b[n + 1] = y1; b[n + 2] = z1;
        b[n + 3] = x2; b[n + 4] = y2; b[n + 5] = z2;
        return n + 6;
    }

    private VoxelSphereGeometry() {}
}
