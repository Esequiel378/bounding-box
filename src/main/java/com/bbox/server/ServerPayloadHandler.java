package com.bbox.server;

import com.bbox.net.PlaceBlockPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-side handler for {@link PlaceBlockPayload}. Because the server is authoritative, it
 * can place a block at the requested position even with no supporting neighbour ("mid-air"),
 * which is exactly what the sphere easy-place feature needs and which a client-only
 * {@code useItemOn} cannot do.
 *
 * <p>Guards against abuse: the target must be within (block reach + padding) of the player,
 * inside the world, in a loaded chunk, currently replaceable, and the held item must be a
 * block that can survive there. Survival players are charged one item.
 */
public final class ServerPayloadHandler {

    /** Extra reach beyond the player's normal block-interaction range (mid-air fill needs a little). */
    private static final double RANGE_PADDING = 3.0;

    public static void handlePlace(PlaceBlockPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player == null) {
                return;
            }
            Level level = player.level();
            BlockPos pos = payload.pos();

            if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) {
                return;
            }
            if (!player.isWithinBlockInteractionRange(pos, RANGE_PADDING)) {
                return; // too far — reject
            }
            if (!level.getBlockState(pos).canBeReplaced()) {
                return; // occupied
            }

            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof BlockItem blockItem)) {
                return; // only place actual blocks
            }
            BlockState state = blockItem.getBlock().defaultBlockState();
            if (!state.canSurvive(level, pos)) {
                return; // e.g. a torch/snow layer can't float; full cubes always can
            }

            if (level.setBlockAndUpdate(pos, state) && !player.hasInfiniteMaterials()) {
                held.shrink(1);
            }
        });
    }

    private ServerPayloadHandler() {}
}
