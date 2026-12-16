package dev.strengthphone.client.app;

import dev.strengthphone.client.CallState;
import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.*;

public class FaceTimeApp extends App {
    private final List<PlayerInfo> online = new ArrayList<>();
    private long lastBuild;
    private float scroll;
    private final TextField quick = new TextField();

    public FaceTimeApp(PhoneScreen p) {
        super(p);
        quick.max = 100;
    }

    @Override public boolean wantsText() { return quick.focused; }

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
        boolean comp = CallState.hasCompanion();
        Gfx.rrect(g, 12, 62, W - 24, 28, 8, comp ? 0xFF16361F : 0xFF3A2E12);
        List<String> l = Gfx.wrap(comp ? "Companion detected: calls ring on the other player's phone."
                : "No companion on this server: calls send a /" + PhoneConfig.get().messageCommand + " ping.", W - 40, 0.65f);
        for (int i = 0; i < l.size() && i < 2; i++) Gfx.text(g, l.get(i), 18, 66 + i * 10, comp ? 0xFF8EE08E : 0xFFE8C65A, 0.65f, false);
        if (!CallState.lastEvent.isEmpty() && System.currentTimeMillis() - CallState.lastEventAt < 6000)
            Gfx.textC(g, CallState.lastEvent, W / 2f, bottom + 6, 0xFFFF9F0A, 0.75f, false);
    }

    private void bigFace(GuiGraphics g, int size, int y) {
        PlayerInfo pi = PhoneScreen.peerInfo();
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
        bg(g);
        bigFace(g, 110, 56);
        // self tile (picture-in-picture)
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            PlayerInfo me = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
            Gfx.rrect(g, W - 58, 36, 46, 46, 8, 0xFF000000);
            Gfx.avatar(g, mc.player.getName().getString(), me, W - 55, 39, 40);
        }
        long s = (System.currentTimeMillis() - CallState.since) / 1000;
        Gfx.textC(g, CallState.peerName, W / 2f, 182, 0xFFFFFFFF, 1.5f, false);
        Gfx.textC(g, String.format("%d:%02d", s / 60, s % 60), W / 2f, 200, 0xFF8EE08E, 1f, false);
        quick.draw(g, 10, 262, W - 20, 20, "Send a quick message", 0xFF2A2F3A, 0xFFFFFFFF, 0xFF8E9AAE);
        Gfx.textC(g, "Enter sends via /" + PhoneConfig.get().messageCommand, W / 2f, 286, 0xFF6C7686, 0.6f, false);
        roundBtn(g, W / 2, 335, 0xFFFF3B30, false, mx, my);
        Gfx.textC(g, "End", W / 2f, 365, 0xFFFFFFFF, 0.75f, false);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        switch (CallState.phase) {
            case IDLE -> {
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
                quick.focused = Gfx.in(mx, my, 10, 262, W - 20, 20);
                if (Gfx.in(mx, my, W / 2 - 24, 311, 48, 48)) CallState.end();
            }
        }
        return true;
    }

    @Override public void scroll(float a) { scroll -= a * 24; }
    @Override public void typed(char c) { quick.type(c); }

    @Override
    public void key(int key, boolean down) {
        if (down && quick.key(key) && !quick.text.isBlank() && CallState.phase == CallState.Phase.CONNECTED) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null)
                mc.player.connection.sendCommand(PhoneConfig.get().messageCommand + " " + CallState.peerName + " " + quick.text);
            quick.text = "";
        }
    }
}
