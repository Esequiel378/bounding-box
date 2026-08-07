package com.bbox.client;

import com.bbox.BoundingBoxMod;
import com.bbox.Config;
import com.bbox.client.overlay.BeaconOverlayRenderer;
import com.bbox.client.overlay.BeaconScanner;
import com.bbox.client.overlay.LightOverlayRenderer;
import com.bbox.client.overlay.LightScanner;
import com.bbox.client.overlay.OverlayToggles;
import com.bbox.client.overlay.RenderUtil;
import com.bbox.client.overlay.SpawnSphereRenderer;
import com.bbox.client.overlay.SpawnerOverlayRenderer;
import com.bbox.client.overlay.SpawnerScanner;
import com.bbox.net.StructureBoxesPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

/** Client-only orchestrator: handles overlay toggle keys and drives the render passes. */
@EventBusSubscriber(modid = BoundingBoxMod.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();

        while (Keybinds.TOGGLE_BOXES.consumeClick()) {
            OverlayToggles.flip(Config.BOXES_ENABLED);
        }
        while (Keybinds.TOGGLE_SPHERE.consumeClick()) {
            OverlayToggles.flip(Config.SPHERE_ENABLED);
        }
        while (Keybinds.LOCK_SPHERE.consumeClick()) {
            if (mc.player != null) {
                SpawnSphereRenderer.toggleLock(mc.player.position());
            }
        }
        while (Keybinds.TOGGLE_LIGHT.consumeClick()) {
            OverlayToggles.flip(Config.LIGHT_ENABLED);
        }
        while (Keybinds.TOGGLE_SPAWNER.consumeClick()) {
            OverlayToggles.flip(Config.SPAWNER_ENABLED);
        }
        while (Keybinds.TOGGLE_BEACON.consumeClick()) {
            OverlayToggles.flip(Config.BEACON_ENABLED);
        }
        while (Keybinds.TOGGLE_SPHERE_PLACE.consumeClick()) {
            OverlayToggles.flip(Config.SPHERE_EASY_PLACE);
            if (mc.player != null) {
                boolean on = Config.SPHERE_EASY_PLACE.get();
                String note = on && !Config.SPHERE_ENABLED.get() ? " (enable the sphere with K)" : "";
                mc.player.sendOverlayMessage(
                        Component.literal("Sphere Easy Place: " + (on ? "ON" : "OFF") + note));
            }
        }
        while (Keybinds.OPEN_CONFIG.consumeClick()) {
            ClientModEvents.openConfigScreen();
        }

        // Easy place: while the mode is on and vanilla use is held, place onto the sphere shell.
        SphereEasyPlace.tickCooldown();
        if (Config.SPHERE_ENABLED.get() && Config.SPHERE_EASY_PLACE.get() && mc.options.keyUse.isDown()) {
            SphereEasyPlace.tryPlaceHeld(mc);
        }

        // Scans run on the tick thread (never per frame) and only when needed.
        if (mc.level != null && mc.player != null) {
            BlockPos playerPos = mc.player.blockPosition();
            if (Config.LIGHT_ENABLED.get()) {
                LightScanner.maybeRescan(mc.level, playerPos);
            }
            if (Config.SPAWNER_ENABLED.get()) {
                SpawnerScanner.maybeRescan(mc.level, playerPos);
            }
            if (Config.BEACON_ENABLED.get()) {
                BeaconScanner.maybeRescan(mc.level, playerPos);
            }
        }
    }

    // Suppress the vanilla right-click ONLY while easy-place is actually targeting a shell cell,
    // so our tick handler owns that placement (no double-place) and you can spam right-click on
    // the shell. When you're aiming away from the shell — or too far from it — vanilla use is
    // left alone, so normal placement/interaction works everywhere else.
    @SubscribeEvent
    public static void onUseInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        if (Config.SPHERE_ENABLED.get() && Config.SPHERE_EASY_PLACE.get()
                && SphereEasyPlace.isTargetingShell(Minecraft.getInstance())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    // 26.1 split RenderLevelStageEvent into per-stage subclasses. Drawing after
    // translucent blocks keeps lines visible through water/glass.
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        boolean boxesOn = Config.BOXES_ENABLED.get();
        boolean sphereOn = Config.SPHERE_ENABLED.get();
        boolean lightOn = Config.LIGHT_ENABLED.get();
        boolean spawnerOn = Config.SPAWNER_ENABLED.get();
        boolean beaconOn = Config.BEACON_ENABLED.get();
        if (!boxesOn && !sphereOn && !lightOn && !spawnerOn && !beaconOn) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        var camState = event.getLevelRenderState().cameraRenderState;
        Vec3 cam = camState.pos;
        Quaternionf camOrientation = camState.orientation;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        var player = mc.player;

        List<StructureBoxesPayload.Box> boxes = ClientBoxStore.snapshot();
        int mainColor = Config.MAIN_COLOR.get();
        int pieceColor = Config.PIECE_COLOR.get();
        Config.Detail outlineMode = Config.OUTLINE_MODE.get();

        // === Pass 1: all line geometry into one shared buffer, then one flush. ===
        VertexConsumer lines = buffers.getBuffer(RenderTypes.lines());
        if (boxesOn) {
            for (StructureBoxesPayload.Box b : boxes) {
                if (!shows(b, outlineMode)) {
                    continue;
                }
                int color = b.main() ? mainColor : pieceColor;
                VoxelShape shape = Shapes.create(boxOf(b));
                ShapeRenderer.renderShape(pose, lines, shape, -cam.x, -cam.y, -cam.z, color, 1.0f);
            }
        }
        if (sphereOn && player != null) {
            SpawnSphereRenderer.render(pose, lines, cam, SpawnSphereRenderer.centerFor(player.position()));
        }
        if (lightOn && !Config.LIGHT_SHOW_NUMBERS.get()) {
            LightOverlayRenderer.renderMarkers(pose, lines, cam, LightScanner.snapshot());
        }
        if (spawnerOn) {
            SpawnerOverlayRenderer.render(pose, lines, cam, SpawnerScanner.snapshot());
        }
        if (beaconOn) {
            BeaconOverlayRenderer.render(pose, lines, cam, BeaconScanner.snapshot());
        }
        // Easy-place preview: recompute the crosshair target from the render camera (kept in
        // sync with what placement will use), and highlight the exact cell it would fill.
        if (sphereOn && Config.SPHERE_EASY_PLACE.get() && player != null) {
            BlockPos tp = SphereEasyPlace.updatePreview(mc);
            if (tp != null) {
                AABB tbox = new AABB(tp.getX(), tp.getY(), tp.getZ(),
                        tp.getX() + 1.0, tp.getY() + 1.0, tp.getZ() + 1.0);
                ShapeRenderer.renderShape(pose, lines, Shapes.create(tbox),
                        -cam.x, -cam.y, -cam.z, 0xFF00FF00, 2.0f);
            }
        } else {
            SphereEasyPlace.clearPreview();
        }
        buffers.endBatch();

        // === Pass 2: all text, AFTER the line buffer is flushed (avoids "Not building!"). ===
        Config.Detail labelMode = Config.LABEL_MODE.get();
        boolean boxLabels = boxesOn && labelMode != Config.Detail.OFF;
        boolean lightNumbers = lightOn && Config.LIGHT_SHOW_NUMBERS.get();
        if (boxLabels || lightNumbers) {
            Font font = mc.font;
            if (boxLabels) {
                for (StructureBoxesPayload.Box b : boxes) {
                    if (b.label().isEmpty() || !shows(b, labelMode)) {
                        continue;
                    }
                    AABB box = boxOf(b);
                    double lx = (box.minX + box.maxX) / 2.0;
                    double lz = (box.minZ + box.maxZ) / 2.0;
                    double dx = lx - cam.x, dz = lz - cam.z;
                    if (dx * dx + dz * dz > RenderUtil.LABEL_RANGE_SQ) {
                        continue;
                    }
                    int color = (b.main() ? mainColor : pieceColor) | 0xFF000000;
                    RenderUtil.drawBillboardLabel(font, buffers, pose, camOrientation, cam,
                            lx, box.maxY + 0.4, lz, b.label(), color, Font.DisplayMode.SEE_THROUGH);
                }
            }
            if (lightNumbers) {
                LightOverlayRenderer.renderNumbers(font, buffers, pose, camOrientation, cam,
                        LightScanner.snapshot());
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
            return true;
        }
        return switch (mode) {
            case STRUCTURES -> false;
            case ROOMS -> !b.label().equals("jigsaw");
            default -> true;
        };
    }

    /** Inclusive block-space box -> renderable AABB (max + 1 to span the block). */
    private static AABB boxOf(StructureBoxesPayload.Box b) {
        return new AABB(
                b.minX(), b.minY(), b.minZ(),
                b.maxX() + 1.0, b.maxY() + 1.0, b.maxZ() + 1.0);
    }

    private ClientGameEvents() {}
}
