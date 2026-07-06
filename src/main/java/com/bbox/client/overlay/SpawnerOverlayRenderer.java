package com.bbox.client.overlay;

import com.bbox.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Draws, for each nearby spawner, the mob spawn-area box and the player-activation
 * range sphere, using vanilla {@code BaseSpawner} defaults (spawnRange 4, required
 * player range 16 — correct for player-placed and standard dungeon spawners; the
 * exact per-spawner NBT is private and generally not synced to the client).
 */
public final class SpawnerOverlayRenderer {

    private static final int SPAWN_RANGE = 4;       // BaseSpawner default: mobs spawn within +-4 (x/z), +-1 (y)
    private static final int ACTIVATION_RANGE = 16; // BaseSpawner default requiredPlayerRange

    public static void render(PoseStack pose, VertexConsumer lines, Vec3 cam, List<BlockPos> spawners) {
        if (spawners.isEmpty()) {
            return;
        }
        boolean showBox = Config.SPAWNER_SHOW_BOX.get();
        boolean showSphere = Config.SPAWNER_SHOW_SPHERE.get();
        int boxColor = Config.SPAWNER_BOX_COLOR.get();
        int sphereColor = Config.SPAWNER_SPHERE_COLOR.get();
        float[] sphere = showSphere
                ? SphereGeometry.get(ACTIVATION_RANGE, Config.SPAWNER_SPHERE_SEGMENTS.get())
                : null;

        for (BlockPos pos : spawners) {
            if (showBox) {
                AABB box = new AABB(
                        pos.getX() - SPAWN_RANGE, pos.getY() - 1, pos.getZ() - SPAWN_RANGE,
                        pos.getX() + SPAWN_RANGE + 1, pos.getY() + 2, pos.getZ() + SPAWN_RANGE + 1);
                ShapeRenderer.renderShape(pose, lines, Shapes.create(box),
                        -cam.x, -cam.y, -cam.z, boxColor, 1.0f);
            }
            if (showSphere) {
                SphereGeometry.render(pose, lines,
                        pos.getX() + 0.5 - cam.x, pos.getY() + 0.5 - cam.y, pos.getZ() + 0.5 - cam.z,
                        sphere, sphereColor);
            }
        }
    }

    private SpawnerOverlayRenderer() {}
}
