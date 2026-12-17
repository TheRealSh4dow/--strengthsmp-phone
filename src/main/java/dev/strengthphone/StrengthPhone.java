package dev.strengthphone;

import dev.strengthphone.net.PhoneSignal;
import dev.strengthphone.net.VideoFrame;
import dev.strengthphone.net.VoiceChunk;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Common entrypoint. On a client this only registers packet types. When the jar is ALSO installed on a server it acts
 * as the optional "companion": it relays FaceTime signals, video frames and voice between two players who both run
 * the mod and where the callee has ACCEPTED a ring from the caller. It never touches commands, permissions or the world.
 */
public class StrengthPhone implements ModInitializer {
    public static final String MOD_ID = "strengthphone";
    private static final Set<String> KINDS = Set.of("RING", "ACCEPT", "DECLINE", "END");
    private static final Map<UUID, Long> LAST_RING = new HashMap<>();
    /** callee -> caller, while a ring is pending. */
    private static final Map<UUID, UUID> PENDING = new HashMap<>();
    private static final Map<UUID, Long> PENDING_AT = new HashMap<>();
    /** both directions of every accepted call. */
    private static final Map<UUID, UUID> PEERS = new HashMap<>();
    private static final Map<UUID, long[]> VIDEO_RATE = new HashMap<>();   // {windowStart, count}
    private static final Map<UUID, long[]> VOICE_RATE = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(PhoneSignal.TYPE, PhoneSignal.CODEC);
        PayloadTypeRegistry.playS2C().register(PhoneSignal.TYPE, PhoneSignal.CODEC);
        PayloadTypeRegistry.playC2S().register(VideoFrame.TYPE, VideoFrame.CODEC);
        PayloadTypeRegistry.playS2C().register(VideoFrame.TYPE, VideoFrame.CODEC);
        PayloadTypeRegistry.playC2S().register(VoiceChunk.TYPE, VoiceChunk.CODEC);
        PayloadTypeRegistry.playS2C().register(VoiceChunk.TYPE, VoiceChunk.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PhoneSignal.TYPE, (payload, context) -> {
            ServerPlayer from = context.player();
            if (!KINDS.contains(payload.kind())) return;
            UUID target;
            try {
                target = UUID.fromString(payload.uuid());
            } catch (IllegalArgumentException e) {
                return;
            }
            ServerPlayer to = context.server().getPlayerList().getPlayer(target);
            if (to == null || to == from) return;
            if (!ServerPlayNetworking.canSend(to, PhoneSignal.TYPE)) return; // target has no phone mod
            UUID f = from.getUUID();
            long now = System.currentTimeMillis();

            switch (payload.kind()) {
                case "RING" -> {                                   // anti-spam: one ring per 3 s per caller
                    Long last = LAST_RING.get(f);
                    if (last != null && now - last < 3000) return;
                    LAST_RING.put(f, now);
                    PENDING.put(target, f);
                    PENDING_AT.put(target, now);
                }
                case "ACCEPT" -> {                                 // only valid if `target` really rang `from`
                    Long at = PENDING_AT.get(f);
                    if (!target.equals(PENDING.get(f)) || at == null || now - at > 40000) return;
                    PENDING.remove(f);
                    PENDING_AT.remove(f);
                    PEERS.put(f, target);
                    PEERS.put(target, f);
                }
                case "DECLINE" -> {
                    if (target.equals(PENDING.get(f))) { PENDING.remove(f); PENDING_AT.remove(f); }
                }
                default -> {                                       // END
                    if (target.equals(PEERS.get(f))) { PEERS.remove(f); PEERS.remove(target); }
                    if (target.equals(PENDING.get(f))) { PENDING.remove(f); PENDING_AT.remove(f); }
                    if (f.equals(PENDING.get(target))) { PENDING.remove(target); PENDING_AT.remove(target); }
                }
            }
            ServerPlayNetworking.send(to, new PhoneSignal(payload.kind(), f.toString(), from.getName().getString()));
        });

        ServerPlayNetworking.registerGlobalReceiver(VideoFrame.TYPE, (payload, context) -> {
            if (payload.data().length > 20000 || !allow(VIDEO_RATE, context.player().getUUID(), 12)) return;
            relay(context, new VideoFrame(payload.data()), VideoFrame.TYPE);
        });
        ServerPlayNetworking.registerGlobalReceiver(VoiceChunk.TYPE, (payload, context) -> {
            if (payload.data().length > 4000 || !allow(VOICE_RATE, context.player().getUUID(), 25)) return;
            relay(context, new VoiceChunk(payload.data()), VoiceChunk.TYPE);
        });
    }

    private static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void relay(
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.Context context, T out,
            net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T> type) {
        UUID peer = PEERS.get(context.player().getUUID());
        if (peer == null) return;
        ServerPlayer to = context.server().getPlayerList().getPlayer(peer);
        if (to == null) {
            PEERS.remove(context.player().getUUID());
            PEERS.remove(peer);
            return;
        }
        if (ServerPlayNetworking.canSend(to, type)) ServerPlayNetworking.send(to, out);
    }

    /** At most `perSecond` packets per player per second. */
    private static boolean allow(Map<UUID, long[]> rates, UUID id, int perSecond) {
        long now = System.currentTimeMillis();
        long[] r = rates.computeIfAbsent(id, k -> new long[]{now, 0});
        if (now - r[0] > 1000) { r[0] = now; r[1] = 0; }
        return ++r[1] <= perSecond;
    }
}
