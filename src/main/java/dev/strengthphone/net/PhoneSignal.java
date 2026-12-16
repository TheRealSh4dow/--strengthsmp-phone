package dev.strengthphone.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * The only packet the optional companion uses. kind = RING | ACCEPT | DECLINE | END.
 * Client -> server: {@code uuid} is the TARGET player. Server -> client: {@code uuid}/{@code name} are the SENDER
 * (filled in by the server, so clients cannot spoof who is calling).
 */
public record PhoneSignal(String kind, String uuid, String name) implements CustomPacketPayload {
    public static final Type<PhoneSignal> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("strengthphone", "signal"));

    public static final StreamCodec<ByteBuf, PhoneSignal> CODEC =
            ByteBufCodecs.STRING_UTF8.map(PhoneSignal::decode, PhoneSignal::encode);

    private static String encode(PhoneSignal s) {
        return s.kind + "|" + s.uuid + "|" + s.name;
    }

    private static PhoneSignal decode(String raw) {
        String[] p = raw.split("\\|", 3);
        return new PhoneSignal(p.length > 0 ? p[0] : "", p.length > 1 ? p[1] : "", p.length > 2 ? p[2] : "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
