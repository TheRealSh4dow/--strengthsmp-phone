package dev.strengthphone.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** One compressed FaceTime video frame (deflated RGB565, 64x96). Relayed only between two players in an accepted call. */
public record VideoFrame(byte[] data) implements CustomPacketPayload {
    public static final Type<VideoFrame> TYPE = new Type<>(Identifier.fromNamespaceAndPath("strengthphone", "video"));
    public static final StreamCodec<ByteBuf, VideoFrame> CODEC = ByteBufCodecs.BYTE_ARRAY.map(VideoFrame::new, VideoFrame::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
