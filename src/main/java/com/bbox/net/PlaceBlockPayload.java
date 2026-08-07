package com.bbox.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> server request to place the player's held block at {@code pos}, for the sphere
 * easy-place feature. The server has authority, so it can place the block even mid-air
 * (no supporting neighbour required) — subject to the server-side range/replaceable checks
 * in {@code ServerPayloadHandler}.
 */
public record PlaceBlockPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<PlaceBlockPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("bbox", "place_block"));

    public static final StreamCodec<FriendlyByteBuf, PlaceBlockPayload> STREAM_CODEC =
            StreamCodec.ofMember(PlaceBlockPayload::write, PlaceBlockPayload::new);

    // Decode constructor used by the stream codec.
    public PlaceBlockPayload(FriendlyByteBuf buf) {
        this(buf.readBlockPos());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
    }

    @Override
    public Type<PlaceBlockPayload> type() {
        return TYPE;
    }
}
