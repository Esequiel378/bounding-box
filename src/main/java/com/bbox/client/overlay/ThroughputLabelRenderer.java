package com.bbox.client.overlay;

import com.bbox.Config;
import com.bbox.farm.Unit;
import com.bbox.net.ThroughputPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Draws the live rate as a floating label above each marked hopper. */
public final class ThroughputLabelRenderer {

    private static final Unit[] UNITS = Unit.values();

    public static void render(Font font, MultiBufferSource buffers, PoseStack pose,
                              Quaternionf camOrientation, Vec3 cam, List<ThroughputPayload.Tap> taps) {
        if (taps.isEmpty()) {
            return;
        }
        double range = Config.THROUGHPUT_RANGE.get();
        double rangeSq = range * range;
        for (ThroughputPayload.Tap tap : taps) {
            double cx = tap.x() + 0.5;
            double cz = tap.z() + 0.5;
            double dx = cx - cam.x, dz = cz - cam.z;
            if (dx * dx + dz * dz > rangeSq) {
                continue;
            }
            Unit unit = UNITS[Math.floorMod(tap.unit(), UNITS.length)];
            String text = fmt(tap.rate()) + " " + unit.suffix();
            RenderUtil.drawBillboardLabel(font, buffers, pose, camOrientation, cam,
                    cx, tap.y() + 1.4, cz, text, 0xFFFFFFFF, Font.DisplayMode.SEE_THROUGH);
        }
    }

    private static String fmt(float v) {
        return v >= 100 ? String.format("%.0f", v) : String.format("%.1f", v);
    }

    private ThroughputLabelRenderer() {}
}
