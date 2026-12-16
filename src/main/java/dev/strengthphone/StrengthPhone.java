package dev.strengthphone;

import dev.strengthphone.net.PhoneSignal;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Common entrypoint. On a client this only registers the packet type (nothing else happens, so joining vanilla
 * servers is unaffected). When the jar is ALSO installed on a server it acts as the optional "companion": it relays
 * FaceTime ring/accept/decline/end signals between two players who both run the mod. It never touches server
 * internals, permissions, commands or world data.
 */
public class StrengthPhone implements ModInitializer {
    public static final String MOD_ID = "strengthphone";
    private static final Set<String> KINDS = Set.of("RING", "ACCEPT", "DECLINE", "END");
    private static final Map<UUID, Long> LAST_RING = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(PhoneSignal.TYPE, PhoneSignal.CODEC);
        PayloadTypeRegistry.playS2C().register(PhoneSignal.TYPE, PhoneSignal.CODEC);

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

            if (payload.kind().equals("RING")) { // anti-spam: one ring per 3 s per caller
                long now = System.currentTimeMillis();
                Long last = LAST_RING.get(from.getUUID());
                if (last != null && now - last < 3000) return;
                LAST_RING.put(from.getUUID(), now);
            }
            ServerPlayNetworking.send(to, new PhoneSignal(payload.kind(), from.getUUID().toString(),
                    from.getName().getString()));
        });
    }
}
