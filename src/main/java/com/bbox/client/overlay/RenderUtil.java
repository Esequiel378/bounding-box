package com.bbox.client.overlay;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Shared rendering helpers used by every overlay. */
public final class RenderUtil {

    public static final int FULL_BRIGHT = 0xF000F0;
    public static final double LABEL_RANGE_SQ = 64.0 * 64.0;

    /**
     * Emits one camera-relative line segment into a {@code RenderTypes.lines()} buffer,
     * mirroring how {@code ShapeRenderer.renderShape} builds box edges (position +
     * color + segment-direction normal + line width, two vertices per segment).
     */
    public static void addLine(VertexConsumer vc, PoseStack.Pose pose,
                               float x1, float y1, float z1,
                               float x2, float y2, float z2,
                               int argb, float width) {
        float nx = x2 - x1, ny = y2 - y1, nz = z2 - z1;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1.0e-6f) {
            nx /= len; ny /= len; nz /= len;
        } else {
            nx = 0; ny = 1; nz = 0;
        }
        vc.addVertex(pose, x1, y1, z1).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(width);
        vc.addVertex(pose, x2, y2, z2).setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(width);
    }

    /**
     * Draws billboarded text at a world position. Vanilla gizmo recipe: orient with the
     * camera quaternion, POSITIVE x-scale (negative mirrors + backface-culls the quad).
     */
    public static void drawBillboardLabel(Font font, MultiBufferSource buffers, PoseStack pose,
                                          Quaternionf camOrientation, Vec3 cam,
                                          double wx, double wy, double wz,
                                          String text, int color, Font.DisplayMode displayMode) {
        pose.pushPose();
        pose.translate(wx - cam.x, wy - cam.y, wz - cam.z);
        pose.mulPose(camOrientation);
        pose.scale(0.025f, -0.025f, 0.025f);
        Matrix4f matrix = pose.last().pose();
        float x = -font.width(text) / 2.0f;
        font.drawInBatch(text, x, 0.0f, color, false, matrix, buffers,
                displayMode, 0, FULL_BRIGHT);
        pose.popPose();
    }

    private RenderUtil() {}
}
