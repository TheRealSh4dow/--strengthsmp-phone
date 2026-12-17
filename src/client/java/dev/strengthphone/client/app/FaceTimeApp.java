package dev.strengthphone.client.app;

import dev.strengthphone.client.CallState;
import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import dev.strengthphone.client.video.CallVideo;
import dev.strengthphone.client.video.PovCapture;
import dev.strengthphone.client.video.VideoView;
import dev.strengthphone.client.video.VoiceIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.*;

public class FaceTimeApp extends App {
    private final List<PlayerInfo> online = new ArrayList<>();
    private long lastBuild;
    private float scroll;

    public FaceTimeApp(PhoneUI p) {
        super(p);
    }



    private void rebuild() {
        online.clear();
        Minecraft mc = Minecraft.getInstance();
        var conn = mc.getConnection();
        if (conn == null || mc.player == null) return;
        for (PlayerInfo pi : conn.getOnlinePlayers())
            if (!pi.getProfile().id().equals(mc.player.getUUID())) online.add(pi);
        online.sort(Comparator.comparing(pi -> pi.getProfile().name().toLowerCase()));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        if (System.currentTimeMillis() - lastBuild > 500) {
            lastBuild = System.currentTimeMillis();
            rebuild();
        }
        switch (CallState.phase) {
            case IDLE -> renderList(g, mx, my);
            case INCOMING -> renderIncoming(g, mx, my);
            case OUTGOING -> renderOutgoing(g, mx, my);
            case CONNECTED -> renderConnected(g, mx, my);
        }
    }

    private void bg(GuiGraphics g) {
        Gfx.rrectGrad(g, 0, 0, W, H, 0, 0xFF1C2430, 0xFF07090D);
    }

    private void renderList(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0xFF000000);
        int top = 96, bottom = H - 24, row = 32;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, online.size() * row - (bottom - top))));
        for (int i = 0; i < online.size(); i++) {
            int y = top + i * row - (int) scroll;
            if (y < top - row || y > bottom) continue;
            PlayerInfo pi = online.get(i);
            String n = pi.getProfile().name();
            Gfx.rrect(g, 8, y, W - 16, row - 3, 10, 0xFF1C1C1E);
            Gfx.avatar(g, n, pi, 14, y + 4, 22);
            Gfx.text(g, n, 44, y + 10, 0xFFFFFFFF, 0.9f, false);
            boolean hover = Gfx.in(mx, my, W - 58, y + 5, 44, 18);
            Gfx.button(g, W - 58, y + 5, 44, 18, "Call", 0xFF30B454, 0xFFFFFFFF, hover);
        }
        if (online.isEmpty()) {
            Gfx.textC(g, "No other players online.", W / 2f, top + 24, 0xFF8E8E93, 0.85f, false);
        }
        g.fill(0, 0, W, top - 2, 0xFF000000);
        g.fill(0, bottom, W, H, 0xFF000000);
        Gfx.text(g, "FaceTime", 14, 34, 0xFFFFFFFF, 1.9f, false);
        Gfx.button(g, W - 84, 30, 70, 16, "Test call", 0xFF3A2466, 0xFFFFFFFF, Gfx.in(mx, my, W - 84, 30, 70, 16));
        boolean comp = CallState.hasCompanion();
        Gfx.rrect(g, 12, 62, W - 24, 28, 8, comp ? 0xFF16361F : 0xFF3A2E12);
        List<String> l = Gfx.wrap(comp ? "Companion detected: calls ring on the other player's phone."
                : "No companion on this server: calls send a /" + PhoneConfig.get().messageCommand + " ping.", W - 40, 0.65f);
        for (int i = 0; i < l.size() && i < 2; i++) Gfx.text(g, l.get(i), 18, 66 + i * 10, comp ? 0xFF8EE08E : 0xFFE8C65A, 0.65f, false);
        if (!CallState.lastEvent.isEmpty() && System.currentTimeMillis() - CallState.lastEventAt < 6000)
            Gfx.textC(g, CallState.lastEvent, W / 2f, bottom + 6, 0xFFFF9F0A, 0.75f, false);
    }

    private void bigFace(GuiGraphics g, int size, int y) {
        PlayerInfo pi = PhoneUI.peerInfo();
        Gfx.rrect(g, W / 2 - size / 2 - 3, y - 3, size + 6, size + 6, 6, 0x33FFFFFF);
        Gfx.avatar(g, CallState.peerName, pi, W / 2 - size / 2, y, size);
    }

    private void renderIncoming(GuiGraphics g, int mx, int my) {
        bg(g);
        bigFace(g, 88, 70);
        Gfx.textC(g, CallState.peerName, W / 2f, 176, 0xFFFFFFFF, 1.5f, false);
        String dots = ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
        Gfx.textC(g, "FaceTime incoming" + dots, W / 2f, 196, 0xFFB0B8C4, 0.9f, false);
        roundBtn(g, 55, 330, 0xFFFF3B30, false, mx, my);
        roundBtn(g, 145, 330, 0xFF30D158, true, mx, my);
        Gfx.textC(g, "Decline", 55, 360, 0xFFFFFFFF, 0.75f, false);
        Gfx.textC(g, "Accept", 145, 360, 0xFFFFFFFF, 0.75f, false);
    }

    private void roundBtn(GuiGraphics g, int cx, int cy, int color, boolean accept, int mx, int my) {
        boolean hover = Gfx.in(mx, my, cx - 24, cy - 24, 48, 48);
        Gfx.circle(g, cx, cy, 24, hover ? Gfx.lerp(color, 0xFFFFFFFF, 0.2f) : color);
        if (accept) {
            Gfx.line(g, cx - 9, cy, cx - 3, cy + 7, 0xFFFFFFFF, 3);
            Gfx.line(g, cx - 3, cy + 7, cx + 10, cy - 8, 0xFFFFFFFF, 3);
        } else {
            Gfx.line(g, cx - 8, cy - 8, cx + 8, cy + 8, 0xFFFFFFFF, 3);
            Gfx.line(g, cx - 8, cy + 8, cx + 8, cy - 8, 0xFFFFFFFF, 3);
        }
    }

    private void renderOutgoing(GuiGraphics g, int mx, int my) {
        bg(g);
        bigFace(g, 88, 70);
        Gfx.textC(g, CallState.peerName, W / 2f, 176, 0xFFFFFFFF, 1.5f, false);
        String dots = ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
        Gfx.textC(g, (CallState.pingOnly ? "Ping sent" : "Calling") + dots, W / 2f, 196, 0xFFB0B8C4, 0.9f, false);
        List<String> l = Gfx.wrap(CallState.note, W - 40, 0.7f);
        for (int i = 0; i < l.size(); i++) Gfx.textC(g, l.get(i), W / 2f, 220 + i * 10, 0xFF8E9AAE, 0.7f, false);
        roundBtn(g, W / 2, 330, 0xFFFF3B30, false, mx, my);
        Gfx.textC(g, "End", W / 2f, 360, 0xFFFFFFFF, 0.75f, false);
    }

    private void renderConnected(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0xFF07050C);
        boolean live = CallVideo.peerLive();
        if (live) VideoView.draw(g, CallVideo.peerFrame, 0, 0, W, 300, false);
        else {
            bigFace(g, 96, 80);
            Gfx.textC(g, CallState.testMode ? "Turn your camera on" : "Waiting for " + CallState.peerName + "'s camera...",
                    W / 2f, 190, 0xFF9A90B8, 0.8f, false);
        }
        // name + timer over the video
        g.fill(0, 0, W, 54, 0x77000000);
        long s = (System.currentTimeMillis() - CallState.since) / 1000;
        Gfx.text(g, CallState.peerName, 14, 30, 0xFFFFFFFF, 1.0f, true);
        Gfx.textR(g, String.format("%d:%02d", s / 60, s % 60), W - 14, 31, 0xFF8EE08E, 0.9f);
        // picture-in-picture (you)
        int px = W - 64, py = 224;
        Gfx.rrect(g, px - 2, py - 2, 56, 82, 6, 0xFF8B3DFF);
        if (CallState.camOn && PovCapture.fresh()) VideoView.draw(g, PovCapture.latest, px, py, 52, 78, CallState.selfie);
        else {
            g.fill(px, py, px + 52, py + 78, 0xFF14102A);
            Gfx.textC(g, "Camera off", px + 26, py + 34, 0xFF9A90B8, 0.6f, false);
        }
        if (CallState.testMode) Gfx.text(g, "Test call: you see and hear yourself", 14, 306, 0xFFE8C65A, 0.65f, false);
        else if (!live && CallState.camOn) Gfx.text(g, "Video needs the phone mod on both sides", 14, 306, 0xFF6F6590, 0.6f, false);
        if (!VoiceIO.micOk) Gfx.text(g, "No microphone found: you can listen but not speak", 14, 316, 0xFFFF6B6B, 0.6f, false);
        // controls
        circ(g, 28, 360, CallState.micMuted ? 0xFFFFFFFF : 0xFF3A2466, mx, my);
        Gfx.rrect(g, 25, 352, 6, 11, 3, CallState.micMuted ? 0xFF111111 : 0xFFFFFFFF);
        g.fill(27, 365, 29, 369, CallState.micMuted ? 0xFF111111 : 0xFFFFFFFF);
        if (CallState.micMuted) Gfx.line(g, 20, 369, 36, 351, 0xFFFF3B30, 2);
        circ(g, 76, 360, CallState.camOn ? 0xFF3A2466 : 0xFFFFFFFF, mx, my);
        Icons.draw(g, "facetime", 66, 350, 20);
        if (!CallState.camOn) Gfx.line(g, 68, 370, 84, 351, 0xFFFF3B30, 2);
        circ(g, 124, 360, CallState.selfie ? 0xFF8B3DFF : 0xFF3A2466, mx, my);
        Gfx.textC(g, "<>", 124, 356, 0xFFFFFFFF, 1.4f, false);
        circ(g, 172, 360, 0xFFFF3B30, mx, my);
        Gfx.line(g, 165, 353, 179, 367, 0xFFFFFFFF, 2);
        Gfx.line(g, 165, 367, 179, 353, 0xFFFFFFFF, 2);
        String[] lab = {CallState.micMuted ? "Unmute" : "Mute", CallState.camOn ? "Camera" : "Cam off", CallState.selfie ? "Front" : "Flip", "End"};
        int[] cx = {28, 76, 124, 172};
        for (int i = 0; i < 4; i++) Gfx.textC(g, lab[i], cx[i], 385, 0xFFB8AED0, 0.6f, false);
    }

    private void circ(GuiGraphics g, int cx, int cy, int color, int mx, int my) {
        boolean hv = Gfx.in(mx, my, cx - 20, cy - 20, 40, 40);
        Gfx.circle(g, cx, cy, 20, hv ? Gfx.lerp(color, 0xFFFFFFFF, 0.15f) : color);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        switch (CallState.phase) {
            case IDLE -> {
                if (Gfx.in(mx, my, W - 84, 30, 70, 16)) { CallState.startTest(); return true; }
                int top = 96, row = 32;
                if (my >= top && my < H - 24) {
                    for (int i = 0; i < online.size(); i++) {
                        int y = top + i * row - (int) scroll;
                        if (Gfx.in(mx, my, W - 58, y + 5, 44, 18)) {
                            PlayerInfo pi = online.get(i);
                            CallState.call(pi.getProfile().id(), pi.getProfile().name());
                            return true;
                        }
                    }
                }
            }
            case INCOMING -> {
                if (Gfx.in(mx, my, 31, 306, 48, 48)) CallState.decline();
                else if (Gfx.in(mx, my, 121, 306, 48, 48)) CallState.accept();
            }
            case OUTGOING -> {
                if (Gfx.in(mx, my, W / 2 - 24, 306, 48, 48)) CallState.end();
            }
            case CONNECTED -> {
                if (Gfx.in(mx, my, 8, 340, 40, 40)) CallState.micMuted = !CallState.micMuted;
                else if (Gfx.in(mx, my, 56, 340, 40, 40)) CallState.camOn = !CallState.camOn;
                else if (Gfx.in(mx, my, 104, 340, 40, 40)) CallState.setSelfie(!CallState.selfie);
                else if (Gfx.in(mx, my, 152, 340, 40, 40)) CallState.end();
            }
        }
        return true;
    }

    @Override public void scroll(float a) { scroll -= a * 24; }
    @Override public void typed(char c) { }
}
