package com.bbox.net;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server -> client packet carrying the structure bounding boxes near a player.
 *
 * Each {@link Box} is an inclusive block-space AABB plus a flag marking whether
 * it is the outer structure box (true) or an inner piece box (false).
 */
public record StructureBoxesPayload(List<Box> boxes) implements CustomPacketPayload {

    public record Box(int minX, int minY, int minZ,
                      int maxX, int maxY, int maxZ,
                      boolean main, String label) {}

    public static final Type<StructureBoxesPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("bbox", "structure_boxes"));

    public static final StreamCodec<FriendlyByteBuf, StructureBoxesPayload> STREAM_CODEC =
            StreamCodec.ofMember(StructureBoxesPayload::write, StructureBoxesPayload::new);

    // Decode constructor used by the stream codec.
    public StructureBoxesPayload(FriendlyByteBuf buf) {
        this(readBoxes(buf));
    }

    private static List<Box> readBoxes(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Box> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Box(
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readBoolean(), buf.readUtf()));
        }
        return list;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(boxes.size());
        for (Box box : boxes) {
            buf.writeVarInt(box.minX());
            buf.writeVarInt(box.minY());
            buf.writeVarInt(box.minZ());
            buf.writeVarInt(box.maxX());
            buf.writeVarInt(box.maxY());
            buf.writeVarInt(box.maxZ());
            buf.writeBoolean(box.main());
            buf.writeUtf(box.label());
        }
    }

    @Override
    public Type<StructureBoxesPayload> type() {
        return TYPE;
    }
}
