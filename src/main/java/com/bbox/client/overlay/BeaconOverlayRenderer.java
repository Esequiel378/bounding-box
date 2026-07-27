package com.bbox.client.overlay;

import com.bbox.Config;
import com.bbox.client.overlay.BeaconScanner.Beacon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the effect area of each nearby beacon as a grid mesh on the boundary walls,
 * in the style of the vanilla F3+G chunk borders — so the edge is legible even when
 * you are standing inside the (large) area, instead of only seeing the far corners.
 *
 * <p>Vanilla applies beacon effects to players within
 * {@code new AABB(pos).inflate(range).expandTowards(0, level.getHeight(), 0)} — a square
 * column extending {@code range} blocks horizontally around the beacon and vertically
 * from {@code beaconY - range} up past the world top. We draw that region, clamped to
 * the world Y limits, gridded on its four vertical walls at {@code gridSpacing} blocks.
 *
 * <p>With {@code fullColumn} off, the box is capped to a {@code +-range} cube instead.
 */
public final class BeaconOverlayRenderer {

    public static void render(PoseStack pose, VertexConsumer lines, Vec3 cam, List<Beacon> beacons) {
        if (beacons.isEmpty()) {
            return;
        }
        int color = Config.BEACON_COLOR.get();
        boolean fullColumn = Config.BEACON_FULL_COLUMN.get();
        int spacing = Math.max(1, Config.BEACON_GRID_SPACING.get());
        PoseStack.Pose p = pose.last();

        for (Beacon b : beacons) {
            BlockPos pos = b.pos();
            int r = b.range();
            double minX = pos.getX() - r;
            double maxX = pos.getX() + 1.0 + r;
            double minZ = pos.getZ() - r;
            double maxZ = pos.getZ() + 1.0 + r;
            double minY = Math.max(pos.getY() - r, b.worldMinY());
            double maxY = fullColumn
                    ? b.worldMaxY() + 1.0          // true effect top: up to the world ceiling
                    : pos.getY() + 1.0 + r;        // compact: a +-range cube

            drawGridWalls(lines, p, cam, minX, minY, minZ, maxX, maxY, maxZ, spacing, color);
        }
    }

    /** Grid the four vertical walls: lines every {@code step} blocks each way, ends always included. */
    private static void drawGridWalls(VertexConsumer lines, PoseStack.Pose p, Vec3 cam,
                                      double minX, double minY, double minZ,
                                      double maxX, double maxY, double maxZ,
                                      int step, int color) {
        // Walls at x = minX and x = maxX, gridded over (z, y).
        for (double x : new double[]{minX, maxX}) {
            for (double z = minZ; z < maxZ; z += step) {
                line(lines, p, cam, x, minY, z, x, maxY, z, color);   // vertical lines
            }
            line(lines, p, cam, x, minY, maxZ, x, maxY, maxZ, color); // trailing edge
            for (double y = minY; y < maxY; y += step) {
                line(lines, p, cam, x, y, minZ, x, y, maxZ, color);   // horizontal lines
            }
            line(lines, p, cam, x, maxY, minZ, x, maxY, maxZ, color); // top edge
        }
        // Walls at z = minZ and z = maxZ, gridded over (x, y).
        for (double z : new double[]{minZ, maxZ}) {
            for (double x = minX; x < maxX; x += step) {
                line(lines, p, cam, x, minY, z, x, maxY, z, color);
            }
            line(lines, p, cam, maxX, minY, z, maxX, maxY, z, color);
            for (double y = minY; y < maxY; y += step) {
                line(lines, p, cam, minX, y, z, maxX, y, z, color);
            }
            line(lines, p, cam, minX, maxY, z, maxX, maxY, z, color);
        }
    }

    private static void line(VertexConsumer lines, PoseStack.Pose p, Vec3 cam,
                             double x1, double y1, double z1, double x2, double y2, double z2, int color) {
        RenderUtil.addLine(lines, p,
                (float) (x1 - cam.x), (float) (y1 - cam.y), (float) (z1 - cam.z),
                (float) (x2 - cam.x), (float) (y2 - cam.y), (float) (z2 - cam.z),
                color, 1.0f);
    }

    private BeaconOverlayRenderer() {}
}
