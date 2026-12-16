package dev.strengthphone.client.app;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** World clock + stopwatch + timer. Stopwatch and timer keep running while the phone is closed. */
public class ClockApp extends App {
    // static so they survive closing the phone
    private static boolean swRunning;
    private static long swStart, swAccum;
    private static final List<Long> LAPS = new ArrayList<>();
    private static boolean tmRunning, tmRinging;
    private static long tmEnd, tmRemain, tmSet;
    private static long ringUntil, nextBeep;

    private int tab;

    public ClockApp(PhoneUI p) {
        super(p);
    }

    @Override public boolean lightStatus() { return true; }

    public static void backgroundTick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (tmRunning && now >= tmEnd) {
            tmRunning = false;
            tmRinging = true;
            tmRemain = 0;
            ringUntil = now + 6000;
            mc.gui.setOverlayMessage(Component.literal("Timer finished!"), false);
            dev.strengthphone.client.Notifications.post("clock", "Timer", "Time's up!");
        }
        if (tmRinging) {
            if (now > ringUntil) tmRinging = false;
            else if (now >= nextBeep) {
                nextBeep = now + 450;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.5f));
            }
        }
    }

    private static long swElapsed() {
        return swAccum + (swRunning ? System.currentTimeMillis() - swStart : 0);
    }

    private static long tmLeft() {
        return tmRunning ? Math.max(0, tmEnd - System.currentTimeMillis()) : tmRemain;
    }

    private static String fmt(long ms, boolean cs) {
        long s = ms / 1000;
        String base = s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60)
                : String.format("%02d:%02d", s / 60, s % 60);
        return cs ? base + String.format(".%02d", (ms % 1000) / 10) : base;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFF000000);
        switch (tab) {
            case 0 -> world(g, mx, my);
            case 1 -> stopwatch(g, mx, my);
            default -> timer(g, mx, my);
        }
        g.fill(0, H - 58, W, H, 0xFF111113);
        String[] names = {"World", "Stopwatch", "Timer"};
        for (int i = 0; i < 3; i++) {
            int x = 8 + i * 61;
            Gfx.rrect(g, x, H - 54, 57, 24, 12, tab == i ? 0xFF2C2C2E : 0xFF111113);
            Gfx.textC(g, names[i], x + 28.5f, H - 46, tab == i ? 0xFFFF9F0A : 0xFF8E8E93, 0.8f, false);
        }
    }

    private void world(GuiGraphics g, int mx, int my) {
        int cx = W / 2, cy = 120;
        LocalTime t = LocalTime.now();
        Gfx.circle(g, cx, cy, 64, 0xFF3A3A3C);
        Gfx.circle(g, cx, cy, 62, 0xFF0C0C0E);
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30;
            int r1 = i % 5 == 0 ? 52 : 57;
            Gfx.line(g, (int) (cx + r1 * Math.sin(a)), (int) (cy - r1 * Math.cos(a)),
                    (int) (cx + 60 * Math.sin(a)), (int) (cy - 60 * Math.cos(a)), i % 5 == 0 ? 0xFFFFFFFF : 0xFF666666, 1);
        }
        Gfx.textC(g, "12", cx, cy - 47, 0xFFFFFFFF, 0.8f, false);
        Gfx.textC(g, "6", cx, cy + 40, 0xFFFFFFFF, 0.8f, false);
        Gfx.text(g, "3", cx + 42, cy - 3, 0xFFFFFFFF, 0.8f, false);
        Gfx.text(g, "9", cx - 46, cy - 3, 0xFFFFFFFF, 0.8f, false);
        double sec = t.getSecond() + t.getNano() / 1e9;
        double min = t.getMinute() + sec / 60, hr = (t.getHour() % 12) + min / 60;
        hand(g, cx, cy, hr * Math.PI / 6, 30, 0xFFFFFFFF, 3);
        hand(g, cx, cy, min * Math.PI / 30, 46, 0xFFFFFFFF, 2);
        hand(g, cx, cy, sec * Math.PI / 30, 54, 0xFFFF9F0A, 1);
        Gfx.circle(g, cx, cy, 3, 0xFFFF9F0A);

        boolean h24 = PhoneConfig.get().use24h;
        Gfx.textC(g, t.format(DateTimeFormatter.ofPattern(h24 ? "HH:mm:ss" : "h:mm:ss a")), W / 2f, 198, 0xFFFFFFFF, 2.2f, false);
        Gfx.textC(g, LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")), W / 2f, 222, 0xFF8E8E93, 0.85f, false);

        Gfx.rrect(g, 12, 246, W - 24, 46, 12, 0xFF1C1C1E);
        Gfx.text(g, "MINECRAFT WORLD", 20, 252, 0xFF8E8E93, 0.65f, false);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            long day = mc.level.getGameTime() / 24000L;
            String w = mc.level.isThundering() ? "Thunderstorm" : mc.level.isRaining() ? "Raining" : "Clear skies";
            Gfx.text(g, "World age: day " + day, 20, 264, 0xFFFFFFFF, 0.9f, false);
            Gfx.text(g, w, 20, 276, 0xFF64B5FF, 0.8f, false);
        }
        Gfx.button(g, 12, 302, W - 24, 20, h24 ? "Use 12-hour time" : "Use 24-hour time", 0xFF2C2C2E, 0xFFFFFFFF,
                Gfx.in(mx, my, 12, 302, W - 24, 20));
    }

    private void hand(GuiGraphics g, int cx, int cy, double a, int len, int c, int t) {
        Gfx.line(g, cx, cy, (int) (cx + len * Math.sin(a)), (int) (cy - len * Math.cos(a)), c, t);
    }

    private void bigButtons(GuiGraphics g, int y, String left, int leftC, String right, int rightC, int mx, int my) {
        Gfx.circle(g, 52, y, 28, Gfx.in(mx, my, 24, y - 28, 56, 56) ? Gfx.lerp(leftC, 0xFFFFFFFF, 0.15f) : leftC);
        Gfx.circle(g, W - 52, y, 28, Gfx.in(mx, my, W - 80, y - 28, 56, 56) ? Gfx.lerp(rightC, 0xFFFFFFFF, 0.15f) : rightC);
        Gfx.textC(g, left, 52, y - 4, 0xFFFFFFFF, 0.85f, false);
        Gfx.textC(g, right, W - 52, y - 4, 0xFFFFFFFF, 0.85f, false);
    }

    private void stopwatch(GuiGraphics g, int mx, int my) {
        Gfx.text(g, "Stopwatch", 14, 34, 0xFFFFFFFF, 1.6f, false);
        Gfx.textC(g, fmt(swElapsed(), true), W / 2f, 84, 0xFFFFFFFF, 2.6f, false);
        bigButtons(g, 150, swRunning ? "Lap" : "Reset", 0xFF3A3A3C, swRunning ? "Stop" : "Start",
                swRunning ? 0xFFB3261E : 0xFF1F8F3F, mx, my);
        for (int i = 0; i < LAPS.size() && i < 7; i++) {
            int idx = LAPS.size() - 1 - i;
            long lap = LAPS.get(idx) - (idx > 0 ? LAPS.get(idx - 1) : 0);
            int y = 200 + i * 16;
            g.fill(14, y - 3, W - 14, y - 2, 0xFF2C2C2E);
            Gfx.text(g, "Lap " + (idx + 1), 16, y + 1, 0xFF8E8E93, 0.8f, false);
            Gfx.textR(g, fmt(lap, true), W - 16, y + 1, 0xFFFFFFFF, 0.8f);
        }
    }

    private void timer(GuiGraphics g, int mx, int my) {
        Gfx.text(g, "Timer", 14, 34, 0xFFFFFFFF, 1.6f, false);
        boolean flash = tmRinging && (System.currentTimeMillis() / 300) % 2 == 0;
        Gfx.textC(g, tmRinging ? "Time's up!" : fmt(tmLeft(), false), W / 2f, 84,
                flash ? 0xFFFF9F0A : 0xFFFFFFFF, tmRinging ? 2.0f : 2.8f, false);
        String[] p = {"+1 min", "+5 min", "+10 min"};
        for (int i = 0; i < 3; i++) {
            int x = 12 + i * 60;
            Gfx.button(g, x, 120, 56, 18, p[i], 0xFF2C2C2E, 0xFFFFFFFF, Gfx.in(mx, my, x, 120, 56, 18));
        }
        boolean active = tmRunning || tmRinging;
        bigButtons(g, 190, "Reset", 0xFF3A3A3C, tmRunning ? "Pause" : "Start", tmRunning ? 0xFFB3261E : 0xFF1F8F3F, mx, my);
        if (active || tmLeft() > 0) Gfx.textC(g, "Runs even while your phone is closed", W / 2f, 232, 0xFF6C6C70, 0.7f, false);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (my >= H - 54 && my < H - 30) {
            for (int i = 0; i < 3; i++) if (Gfx.in(mx, my, 8 + i * 61, H - 54, 57, 24)) tab = i;
            return true;
        }
        long now = System.currentTimeMillis();
        if (tab == 0) {
            if (Gfx.in(mx, my, 12, 302, W - 24, 20)) PhoneConfig.get().use24h = !PhoneConfig.get().use24h;
        } else if (tab == 1) {
            if (Gfx.in(mx, my, W - 80, 122, 56, 56)) {
                if (swRunning) { swAccum += now - swStart; swRunning = false; }
                else { swStart = now; swRunning = true; }
            } else if (Gfx.in(mx, my, 24, 122, 56, 56)) {
                if (swRunning) LAPS.add(swElapsed());
                else { swAccum = 0; LAPS.clear(); }
            }
        } else {
            for (int i = 0; i < 3; i++) {
                if (Gfx.in(mx, my, 12 + i * 60, 120, 56, 18)) {
                    long add = new long[]{60_000, 300_000, 600_000}[i];
                    tmRinging = false;
                    if (tmRunning) tmEnd += add; else { tmRemain += add; tmSet = tmRemain; }
                }
            }
            if (Gfx.in(mx, my, W - 80, 162, 56, 56)) {
                tmRinging = false;
                if (tmRunning) { tmRemain = Math.max(0, tmEnd - now); tmRunning = false; }
                else if (tmRemain > 0) { tmEnd = now + tmRemain; tmRunning = true; }
            } else if (Gfx.in(mx, my, 24, 162, 56, 56)) {
                tmRunning = false;
                tmRinging = false;
                tmRemain = 0;
            }
        }
        return true;
    }
}
