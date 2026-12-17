package dev.strengthphone.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 100 ms of FaceTime voice (8 kHz, 16-bit mono PCM). Relayed only between two players in an accepted call. */
public record VoiceChunk(byte[] data) implements CustomPacketPayload {
    public static final Type<VoiceChunk> TYPE = new Type<>(Identifier.fromNamespaceAndPath("strengthphone", "voice"));
    public static final StreamCodec<ByteBuf, VoiceChunk> CODEC = ByteBufCodecs.BYTE_ARRAY.map(VoiceChunk::new, VoiceChunk::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
