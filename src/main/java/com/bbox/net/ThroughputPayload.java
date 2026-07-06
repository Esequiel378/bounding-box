package com.bbox.net;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server -> client packet carrying the live throughput of each marked hopper in
 * the player's dimension. One {@link Tap} per marker: its block position, the
 * display unit (ordinal into {@code com.bbox.farm.Unit}), and the rolling rate
 * already normalized to that unit. Cumulative total stays server-side (printed
 * to chat on right-click), so it is not in the packet.
 */
public record ThroughputPayload(List<Tap> taps) implements CustomPacketPayload {

    public record Tap(int x, int y, int z, int unit, float rate) {}

    public static final Type<ThroughputPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("bbox", "throughput"));

    public static final StreamCodec<FriendlyByteBuf, ThroughputPayload> STREAM_CODEC =
            StreamCodec.ofMember(ThroughputPayload::write, ThroughputPayload::new);

    public ThroughputPayload(FriendlyByteBuf buf) {
        this(readTaps(buf));
    }

    private static List<Tap> readTaps(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        // Don't trust the wire count for the presize: a ~5-byte packet could
        // otherwise request a 2-billion-element array. No dimension has anywhere
        // near this many marked hoppers.
        if (n < 0 || n > 8192) {
            throw new io.netty.handler.codec.DecoderException("bbox throughput tap count out of range: " + n);
        }
        List<Tap> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Tap(
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readFloat()));
        }
        return list;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(taps.size());
        for (Tap tap : taps) {
            buf.writeVarInt(tap.x());
            buf.writeVarInt(tap.y());
            buf.writeVarInt(tap.z());
            buf.writeVarInt(tap.unit());
            buf.writeFloat(tap.rate());
        }
    }

    @Override
    public Type<ThroughputPayload> type() {
        return TYPE;
    }
}
