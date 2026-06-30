package com.bbox.client.overlay;

import com.bbox.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Draws the cached light-overlay markers — colored crosses (lines) or numbers (text). */
public final class LightOverlayRenderer {

    /** Pass 1: an X on the top face of each SPAWNABLE block (cheap line geometry). */
    public static void renderMarkers(PoseStack pose, VertexConsumer lines, Vec3 cam,
                                     List<LightScanner.Marker> markers) {
        int colorAlways = Config.LIGHT_COLOR_ALWAYS.get();
        int colorNight = Config.LIGHT_COLOR_NIGHT.get();
        PoseStack.Pose p = pose.last();
        for (LightScanner.Marker m : markers) {
            if (m.spawn() == LightScanner.Spawn.NEVER) {
                continue; // crosses mark danger only
            }
            int color = m.spawn() == LightScanner.Spawn.ALWAYS ? colorAlways : colorNight;
            float x0 = (float) (m.x() - cam.x);
            float x1 = (float) (m.x() + 1 - cam.x);
            float z0 = (float) (m.z() - cam.z);
            float z1 = (float) (m.z() + 1 - cam.z);
            // Marker Y is the air block; its floor surface is at that same Y. Lay the X flat on it.
            float y = (float) (m.y() + 0.01 - cam.y);
            RenderUtil.addLine(lines, p, x0, y, z0, x1, y, z1, color, 1.0f);
            RenderUtil.addLine(lines, p, x0, y, z1, x1, y, z0, color, 1.0f);
        }
    }

    /** Pass 2: numeric block-light value over every surface, colored by spawn risk. */
    public static void renderNumbers(Font font, MultiBufferSource buffers, PoseStack pose,
                                     Quaternionf camOrientation, Vec3 cam,
                                     List<LightScanner.Marker> markers) {
        int colorAlways = Config.LIGHT_COLOR_ALWAYS.get();
        int colorNight = Config.LIGHT_COLOR_NIGHT.get();
        int colorSafe = Config.LIGHT_COLOR_SAFE.get();
        for (LightScanner.Marker m : markers) {
            double wx = m.x() + 0.5;
            double wz = m.z() + 0.5;
            double dx = wx - cam.x;
            double dz = wz - cam.z;
            if (dx * dx + dz * dz > RenderUtil.LABEL_RANGE_SQ) {
                continue;
            }
            int base = switch (m.spawn()) {
                case ALWAYS -> colorAlways;
                case NIGHT -> colorNight;
                default -> colorSafe;
            };
            // Camera-facing (readable from any angle), anchored so it rests just on the
            // block's top face instead of burying into it. NORMAL = no through-wall draw.
            RenderUtil.drawBillboardLabel(font, buffers, pose, camOrientation, cam,
                    wx, m.y() + 0.25, wz, Integer.toString(m.light()), base | 0xFF000000,
                    Font.DisplayMode.NORMAL);
        }
    }

    private LightOverlayRenderer() {}
}
