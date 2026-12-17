package dev.strengthphone.client.video;

import dev.strengthphone.client.CallState;
import dev.strengthphone.net.VideoFrame;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Holds the latest frames of a call and sends our own frames to the peer. */
public final class CallVideo {
    public static volatile int[] peerFrame;
    public static volatile long peerAt;

    private CallVideo() {}

    public static void onLocalFrame(int[] f) {
        if (CallState.phase != CallState.Phase.CONNECTED || !CallState.camOn) return;
        if (CallState.testMode) {
            peerFrame = f;
            peerAt = System.currentTimeMillis();
            return;
        }
        if (CallState.hasCompanion()) ClientPlayNetworking.send(new VideoFrame(VideoCodec.pack(f)));
    }

    public static void onRemote(VideoFrame v) {
        if (CallState.phase != CallState.Phase.CONNECTED || CallState.testMode) return;
        int[] f = VideoCodec.unpack(v.data());
        if (f != null) {
            peerFrame = f;
            peerAt = System.currentTimeMillis();
        }
    }

    public static boolean peerLive() {
        return peerFrame != null && System.currentTimeMillis() - peerAt < 2500;
    }

    public static void clear() {
        peerFrame = null;
        peerAt = 0;
    }
}
