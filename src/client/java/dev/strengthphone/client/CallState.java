package dev.strengthphone.client;

import dev.strengthphone.net.PhoneSignal;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.UUID;

/** FaceTime call state machine. Real signalling only works when the server has the companion; otherwise a chat ping. */
public final class CallState {
    public enum Phase { IDLE, OUTGOING, INCOMING, CONNECTED }

    public static Phase phase = Phase.IDLE;
    public static UUID peerId;
    public static String peerName = "";
    public static long since;
    public static boolean pingOnly;
    public static String note = "";
    public static boolean micMuted, camOn = true, selfie, testMode;
    private static net.minecraft.client.CameraType savedCamera;
    public static String lastEvent = "";
    public static long lastEventAt;
    private static long lastRing;

    private CallState() {}

    public static boolean hasCompanion() {
        try {
            return ClientPlayNetworking.canSend(PhoneSignal.TYPE);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void send(String kind, UUID to) {
        if (to != null && hasCompanion()) ClientPlayNetworking.send(new PhoneSignal(kind, to.toString(), ""));
    }

    private static void enterConnected() {
        phase = Phase.CONNECTED;
        since = System.currentTimeMillis();
        micMuted = false;
        camOn = true;
        selfie = false;
        dev.strengthphone.client.video.CallVideo.clear();
        dev.strengthphone.client.video.VoiceIO.start();
    }

    public static void setSelfie(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        if (on == selfie) return;
        if (on) {
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (savedCamera != null) {
            mc.options.setCameraType(savedCamera);
        }
        selfie = on;
    }

    /** Local echo call: you see and hear yourself, to check that camera and microphone work. */
    public static void startTest() {
        if (phase != Phase.IDLE) return;
        Minecraft mc = Minecraft.getInstance();
        peerId = mc.player == null ? null : mc.player.getUUID();
        peerName = "Test call (you)";
        pingOnly = false;
        testMode = true;
        enterConnected();
    }

    private static void reset(String event) {
        if (phase == Phase.CONNECTED) {
            setSelfie(false);
            dev.strengthphone.client.video.VoiceIO.stop();
        }
        testMode = false;
        dev.strengthphone.client.video.CallVideo.clear();
        phase = Phase.IDLE;
        peerId = null;
        note = "";
        if (event != null) {
            lastEvent = event;
            lastEventAt = System.currentTimeMillis();
        }
    }

    public static void call(UUID id, String name) {
        if (phase != Phase.IDLE) return;
        Minecraft mc = Minecraft.getInstance();
        peerId = id;
        peerName = name;
        since = System.currentTimeMillis();
        phase = Phase.OUTGOING;
        if (hasCompanion()) {
            pingOnly = false;
            note = "Ringing " + name + "'s phone...";
            send("RING", id);
        } else {
            pingOnly = true;
            note = "This server has no phone companion, so a chat ping was sent instead.";
            if (PhoneConfig.get().chatPingFallback && mc.player != null) {
                mc.player.connection.sendCommand(PhoneConfig.get().messageCommand + " " + name
                        + " [FaceTime] " + mc.player.getName().getString() + " is calling you!");
            }
        }
    }

    public static void accept() {
        if (phase != Phase.INCOMING) return;
        send("ACCEPT", peerId);
        enterConnected();
    }

    public static void decline() {
        if (phase == Phase.INCOMING) send("DECLINE", peerId);
        reset(null);
    }

    public static void end() {
        if (phase == Phase.IDLE) return;
        if (!pingOnly && !testMode) send("END", peerId);
        reset(null);
    }

    public static void onSignal(PhoneSignal s) {
        UUID id;
        try {
            id = UUID.fromString(s.uuid());
        } catch (IllegalArgumentException e) {
            return;
        }
        switch (s.kind()) {
            case "RING" -> {
                if (phase == Phase.IDLE) {
                    phase = Phase.INCOMING;
                    peerId = id;
                    peerName = s.name();
                    since = System.currentTimeMillis();
                    pingOnly = false;
                    lastRing = 0;
                    Notifications.post("facetime", s.name(), "Incoming FaceTime call");
                } else {
                    send("DECLINE", id); // busy
                }
            }
            case "ACCEPT" -> {
                if (phase == Phase.OUTGOING && id.equals(peerId)) enterConnected();
            }
            case "DECLINE" -> {
                if (phase == Phase.OUTGOING && id.equals(peerId)) reset(peerName + " declined the call");
            }
            case "END" -> {
                if (phase != Phase.IDLE && id.equals(peerId)) reset("Call with " + peerName + " ended");
            }
            default -> {
            }
        }
    }

    public static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (phase == Phase.INCOMING) {
            if (now - lastRing > 1600) {
                lastRing = now;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, 1.3f));
            }
            if (now - since > 30000) {
                Notifications.post("facetime", "Missed FaceTime", "You missed a call from " + peerName);
                decline();
            }
        } else if (phase == Phase.OUTGOING) {
            if (pingOnly && now - since > 12000) reset(null);
            else if (!pingOnly && now - since > 30000) {
                send("END", peerId);
                reset(peerName + " did not answer");
            }
        }
    }

    public static void reset() {
        reset(null);
    }
}
