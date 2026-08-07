package com.bbox.client;

import com.bbox.Config;
import com.bbox.client.overlay.SpawnSphereRenderer;
import com.bbox.net.PlaceBlockPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.Vec3;

/**
 * "Easy place" for the spawn sphere's block shell, in the style of Litematica's easy place.
 *
 * <p>When the mode is on, holding the normal <em>use</em> key (right-click) places the held
 * block into the shell cell your crosshair is pointing at — even over empty air, and even with
 * no supporting neighbour. That last part isn't possible from a client alone, so placement is
 * sent to the server ({@link PlaceBlockPayload}) which has the authority to place mid-air. This
 * requires the mod to be installed on the server.
 *
 * <p>Targeting raytraces the view against the shell (not the world), so it locks onto the
 * outlined box you're looking at and places there exactly — no offset.
 *
 * <p>Shell membership matches the {@code BLOCKS} render: a cell is on the shell if its center
 * is within the radius and at least one neighbour is outside; the center is snapped to grid.
 */
public final class SphereEasyPlace {

    /** Ticks between placements while the use key is held (matches vanilla's right-click delay). */
    private static final int PLACE_DELAY = 4;
    /** Extra reach past normal block range so you can fill mid-air shell cells a little further out. */
    private static final double REACH_PADDING = 2.0;

    private static int cooldown = 0;

    /**
     * The cell currently under the crosshair, computed each frame from the RENDER CAMERA ray
     * (not the player entity's tick-time view vector — those disagree while the mouse moves,
     * which made the preview lag a cell behind the crosshair). Placement consumes this exact
     * cell, so the block always lands in the box the green preview showed.
     */
    private static volatile BlockPos lastTarget = null;

    /** Decrement the placement throttle; call once per client tick. */
    public static void tickCooldown() {
        if (cooldown > 0) {
            cooldown--;
        }
    }

    /** True if the crosshair is on a placeable shell cell — used to gate the use-key restriction. */
    public static boolean isTargetingShell(Minecraft mc) {
        return lastTarget != null;
    }

    /**
     * Recompute the crosshair target from the render camera; call once per frame from the render
     * pass. Returns the cell to highlight (or null). What this returns is what gets placed.
     */
    public static BlockPos updatePreview(Minecraft mc) {
        var camera = mc.gameRenderer.getMainCamera();
        var fwd = camera.forwardVector();
        BlockPos target = targetCell(mc, camera.position(), new Vec3(fwd.x(), fwd.y(), fwd.z()));
        lastTarget = target;
        return target;
    }

    /** Drop the cached target (call when the mode/overlay is not active). */
    public static void clearPreview() {
        lastTarget = null;
    }

    /** Place one shell block if the throttle has elapsed; call each tick while the use key is held. */
    public static void tryPlaceHeld(Minecraft mc) {
        if (cooldown > 0) {
            return;
        }
        BlockPos target = lastTarget;
        if (target == null || mc.player == null || mc.level == null || mc.getConnection() == null) {
            return;
        }
        if (!mc.level.getBlockState(target).canBeReplaced()) {
            return; // filled since the preview frame
        }
        mc.getConnection().send(new ServerboundCustomPayloadPacket(new PlaceBlockPayload(target)));
        mc.player.swing(InteractionHand.MAIN_HAND);
        cooldown = PLACE_DELAY;
    }

    /**
     * The shell cell whose rendered face the crosshair is pointing at.
     *
     * <p>A voxel raycast (Amanatides–Woo DDA) walks the cells the view ray passes through. At
     * every face crossing it checks whether one side of the face is inside the sphere and the
     * other outside — those are exactly the faces the {@code BLOCKS} render draws. The inside
     * cell of the first such crossing is the box you're visually aiming at, whether you look at
     * the wall from inside or outside the sphere. By construction the result is always on the
     * perimeter — a cell that merely gets clipped corner-to-corner (without crossing one of its
     * rendered faces) can never be selected, which is what previously caused off-by-one targets
     * and stray placements at grazing angles.
     */
    private static BlockPos targetCell(Minecraft mc, Vec3 o, Vec3 d) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return null;
        }
        if (!(player.getMainHandItem().getItem() instanceof BlockItem)) {
            return null; // only place actual blocks
        }

        Vec3 center = SpawnSphereRenderer.centerFor(player.position());
        int scx = Mth.floor(center.x);
        int scy = Mth.floor(center.y);
        int scz = Mth.floor(center.z);
        long r2 = (long) Config.SPHERE_RADIUS.get() * Config.SPHERE_RADIUS.get();

        double reach = player.blockInteractionRange() + REACH_PADDING;

        int x = Mth.floor(o.x), y = Mth.floor(o.y), z = Mth.floor(o.z);
        int stepX = d.x > 0 ? 1 : -1, stepY = d.y > 0 ? 1 : -1, stepZ = d.z > 0 ? 1 : -1;
        double tMaxX = boundaryT(o.x, d.x, x, stepX);
        double tMaxY = boundaryT(o.y, d.y, y, stepY);
        double tMaxZ = boundaryT(o.z, d.z, z, stepZ);
        double tDeltaX = d.x != 0 ? Math.abs(1.0 / d.x) : Double.POSITIVE_INFINITY;
        double tDeltaY = d.y != 0 ? Math.abs(1.0 / d.y) : Double.POSITIVE_INFINITY;
        double tDeltaZ = d.z != 0 ? Math.abs(1.0 / d.z) : Double.POSITIVE_INFINITY;

        boolean prevInside = inside(x, y, z, scx, scy, scz, r2);
        int prevX = x, prevY = y, prevZ = z;

        for (int guard = 0; guard < 512; guard++) {
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                if (tMaxX > reach) break;
                x += stepX; tMaxX += tDeltaX;
            } else if (tMaxY < tMaxZ) {
                if (tMaxY > reach) break;
                y += stepY; tMaxY += tDeltaY;
            } else {
                if (tMaxZ > reach) break;
                z += stepZ; tMaxZ += tDeltaZ;
            }

            boolean curInside = inside(x, y, z, scx, scy, scz, r2);

            if (curInside != prevInside) {
                // The ray just crossed a rendered shell face. Target the cell just ENTERED —
                // the far side of the face you're aiming at, one cell further from the player.
                // Aiming at a shell quad from inside fills the box beyond it (building the wall
                // outward); aiming from outside fills the wall box itself.
                BlockPos targetPos = new BlockPos(x, y, z);
                if (targetPos.equals(player.blockPosition())
                        || targetPos.equals(BlockPos.containing(o))) {
                    return null; // never place into the player's own feet/head cell
                }
                if (mc.level.getBlockState(targetPos).canBeReplaced()) {
                    return targetPos;
                }
                return null; // that face's cell is already filled — nothing to place there
            }

            if (!mc.level.getBlockState(new BlockPos(x, y, z)).canBeReplaced()) {
                return null; // solid block before reaching the shell — view is blocked
            }

            prevInside = curInside;
            prevX = x; prevY = y; prevZ = z;
        }
        return null;
    }

    /** Distance along the ray to the next cell boundary on one axis. */
    private static double boundaryT(double origin, double dir, int cell, int step) {
        if (dir == 0) {
            return Double.POSITIVE_INFINITY;
        }
        double next = step > 0 ? (cell + 1) : cell;
        return (next - origin) / dir;
    }

    /** Whether a cell's center is within the sphere radius (matches the BLOCKS render test). */
    private static boolean inside(int x, int y, int z, int scx, int scy, int scz, long r2) {
        long dx = x - scx, dy = y - scy, dz = z - scz;
        return dx * dx + dy * dy + dz * dz <= r2;
    }

    private SphereEasyPlace() {}
}
