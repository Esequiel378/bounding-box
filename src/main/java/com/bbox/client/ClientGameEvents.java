package com.bbox.client;

import com.bbox.BoundingBoxMod;
import com.bbox.Config;
import com.bbox.net.StructureBoxesPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Client-only, GAME event bus: handles the toggle key and draws the boxes + labels. */
@EventBusSubscriber(modid = BoundingBoxMod.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {

    private static final int FULL_BRIGHT = 0xF000F0;
    private static final double LABEL_RANGE_SQ = 64.0 * 64.0;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (Keybinds.TOGGLE.consumeClick()) {
            ClientBoxStore.toggle();
        }
    }

    // 26.1 split RenderLevelStageEvent into per-stage subclasses. Drawing after
    // translucent blocks keeps the lines visible through water/glass like BBOR.
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (!ClientBoxStore.isVisible()) {
            return;
        }
        List<StructureBoxesPayload.Box> boxes = ClientBoxStore.snapshot();
        if (boxes.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        var camState = event.getLevelRenderState().cameraRenderState;
        Vec3 cam = camState.pos;
        // Billboard with the render-state camera orientation + a POSITIVE x-scale,
        // matching vanilla's gizmo text renderer. (Negative x-scale mirrors the quad
        // so its back faces the camera and it gets culled — that was the bug.)
        Quaternionf camOrientation = camState.orientation;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        int mainColor = Config.MAIN_COLOR.get();
        int pieceColor = Config.PIECE_COLOR.get();

        // Pass 1: box outlines (filtered by outlineMode) into the line buffer, then flush.
        Config.Detail outlineMode = Config.OUTLINE_MODE.get();
        VertexConsumer lines = buffers.getBuffer(RenderTypes.lines());
        for (StructureBoxesPayload.Box b : boxes) {
            if (!shows(b, outlineMode)) {
                continue;
            }
            int color = b.main() ? mainColor : pieceColor;
            VoxelShape shape = Shapes.create(boxOf(b));
            // x/y/z offset shifts world coords into camera-relative space.
            ShapeRenderer.renderShape(pose, lines, shape, -cam.x, -cam.y, -cam.z, color, 1.0f);
        }
        buffers.endBatch();

        // Pass 2: labels (filtered by labelMode). MUST come after the line buffer is
        // flushed — text rendering grabs its own buffer and would otherwise end the
        // line batch mid-loop, crashing the next box with "Not building!".
        Config.Detail labelMode = Config.LABEL_MODE.get();
        if (labelMode != Config.Detail.OFF) {
            Font font = mc.font;
            for (StructureBoxesPayload.Box b : boxes) {
                if (b.label().isEmpty() || !shows(b, labelMode)) {
                    continue;
                }
                AABB box = boxOf(b);
                // Only label boxes near the camera — text is expensive per glyph.
                double cx = (box.minX + box.maxX) / 2.0 - cam.x;
                double cz = (box.minZ + box.maxZ) / 2.0 - cam.z;
                if (cx * cx + cz * cz > LABEL_RANGE_SQ) {
                    continue;
                }
                int color = (b.main() ? mainColor : pieceColor) | 0xFF000000;
                drawLabel(font, buffers, pose, camOrientation, cam, box, b.label(), color);
            }
            buffers.endBatch();
        }
    }

    /** Whether a box passes the given detail filter (shared by outlines and labels). */
    private static boolean shows(StructureBoxesPayload.Box b, Config.Detail mode) {
        if (mode == Config.Detail.OFF) {
            return false;
        }
        if (b.main()) {
            return true; // the structure box/name always shows
        }
        return switch (mode) {
            case STRUCTURES -> false;                  // pieces hidden
            case ROOMS -> !b.label().equals("jigsaw");  // hide bare connectors
            default -> true;                            // ALL
        };
    }

    /** Inclusive block-space box -> renderable AABB (max + 1 to span the block). */
    private static AABB boxOf(StructureBoxesPayload.Box b) {
        return new AABB(
                b.minX(), b.minY(), b.minZ(),
                b.maxX() + 1.0, b.maxY() + 1.0, b.maxZ() + 1.0);
    }

    /** Draws billboarded text centered just above the top face of the box. */
    private static void drawLabel(Font font, MultiBufferSource buffers, PoseStack pose,
                                  Quaternionf camOrientation, Vec3 cam, AABB box,
                                  String label, int color) {
        double lx = (box.minX + box.maxX) / 2.0;
        double ly = box.maxY + 0.4;
        double lz = (box.minZ + box.maxZ) / 2.0;

        pose.pushPose();
        pose.translate(lx - cam.x, ly - cam.y, lz - cam.z);
        pose.mulPose(camOrientation);          // face the camera
        pose.scale(0.025f, -0.025f, 0.025f);   // shrink into text space (+x, -y, +z)
        Matrix4f matrix = pose.last().pose();
        float x = -font.width(label) / 2.0f;
        font.drawInBatch(label, x, 0.0f, color, false, matrix, buffers,
                Font.DisplayMode.SEE_THROUGH, 0, FULL_BRIGHT);
        pose.popPose();
    }

    private ClientGameEvents() {}
}
