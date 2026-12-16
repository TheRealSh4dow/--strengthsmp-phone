package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Rail Runners: 3-lane runner. A/D or arrows (or swipe) change lane, W/Up/Space (swipe up) jumps low barriers,
 * S/Down (swipe down) slides under high gantries, trains must be dodged.
 */
public class RailGame extends App {
    private static final int LOW = 0, HIGH = 1, TRAIN = 2, COIN = 3;
    private static final int PY = 330, TOPY = 36;

    private static final class Obj {
        int lane, type;
        float y, len;
    }

    private final Random rnd = new Random();
    private final List<Obj> objs = new ArrayList<>();
    private enum S { READY, RUN, OVER }
    private S state = S.READY;
    private int lane = 1, coins;
    private float laneX = laneX(1), dist, speed, nextGap, jumpT, slideT, scrollTies;
    private int pressX, pressY;
    private boolean pressed;

    public RailGame(PhoneScreen p) {
        super(p);
    }

    private static float laneX(int l) { return W / 2f + (l - 1) * 46; }

    private int score() { return (int) (dist / 25) + coins * 10; }

    private void start() {
        objs.clear();
        state = S.RUN;
        lane = 1;
        laneX = laneX(1);
        dist = 0;
        coins = 0;
        speed = 170;
        nextGap = 60;
        jumpT = slideT = 0;
    }

    private void spawnRow() {
        float y0 = TOPY - 10;
        double r = rnd.nextDouble();
        if (r < 0.35) add(rnd.nextInt(3), pick(), y0);
        else if (r < 0.60) {
            int a = rnd.nextInt(3), b = (a + 1 + rnd.nextInt(2)) % 3;
            add(a, pick(), y0);
            add(b, pick(), y0);
        } else if (r < 0.80) {
            int l = rnd.nextInt(3);
            for (int i = 0; i < 5; i++) add(l, COIN, y0 - i * 20);
        } else {
            int t = rnd.nextBoolean() ? LOW : HIGH;
            for (int l = 0; l < 3; l++) add(l, t, y0);
        }
    }

    private int pick() {
        double r = rnd.nextDouble();
        return r < 0.35 ? LOW : r < 0.6 ? HIGH : TRAIN;
    }

    private void add(int l, int type, float y) {
        Obj o = new Obj();
        o.lane = l;
        o.type = type;
        o.len = type == TRAIN ? 60 + rnd.nextInt(40) : type == COIN ? 8 : 10;
        o.y = y - (type == TRAIN ? o.len : 0);
        objs.add(o);
    }

    private void update(float dt) {
        if (state != S.RUN) return;
        speed = Math.min(400, 170 + dist * 0.012f);
        float d = speed * dt;
        dist += d;
        scrollTies = (scrollTies + d) % 24;
        laneX += (laneX(lane) - laneX) * Math.min(1f, dt * 16f);
        jumpT = Math.max(0, jumpT - dt);
        slideT = Math.max(0, slideT - dt);
        nextGap -= d;
        if (nextGap <= 0) {
            spawnRow();
            nextGap = 130 + rnd.nextInt(90) + speed * 0.15f;
        }
        Iterator<Obj> it = objs.iterator();
        while (it.hasNext()) {
            Obj o = it.next();
            o.y += d;
            if (o.y > H) { it.remove(); continue; }
            if (Math.abs(laneX - laneX(o.lane)) > 15) continue;
            if (o.y + o.len < PY - 10 || o.y > PY + 10) continue;
            switch (o.type) {
                case COIN -> { coins++; it.remove(); }
                case LOW -> { if (jumpT <= 0.05f) crash(); }
                case HIGH -> { if (slideT <= 0) crash(); }
                default -> crash();
            }
            if (state != S.RUN) return;
        }
    }

    private void crash() {
        state = S.OVER;
        PhoneConfig.get().best("railrunners", score());
        PhoneConfig.save();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        update(dt);
        g.fill(0, 0, W, H, 0xFF1B3A2A);
        for (int y = 0; y < H; y += 40) {                 // trackside scenery
            int o = (int) ((y + dist * 0.5f) % H);
            g.fill(6, o, 20, o + 14, 0xFF14301F);
            g.fill(W - 20, (o + 60) % H, W - 6, (o + 60) % H + 14, 0xFF14301F);
        }
        g.fill(26, 0, W - 26, H, 0xFF2B2D33);
        for (int l = 0; l < 3; l++) {
            int cx = (int) laneX(l);
            g.fill(cx - 15, 0, cx - 13, H, 0xFF8B7355);
            g.fill(cx + 13, 0, cx + 15, H, 0xFF8B7355);
            for (int y = (int) scrollTies - 24; y < H; y += 24) g.fill(cx - 20, y, cx + 20, y + 3, 0xFF3C3228);
        }
        for (Obj o : objs) drawObj(g, o);
        drawRunner(g);
        g.fill(0, 0, W, TOPY - 2, 0xFF0E1A14);
        Gfx.text(g, "RAIL RUNNERS", 14, 28, 0xFFFFA24D, 0.8f, false);
        Gfx.textR(g, score() + " pts  coins " + coins + "  best " + PhoneConfig.get().bestOf("railrunners"), W - 14, 28, 0xFFFFFFFF, 0.65f);
        if (state == S.READY) msg(g, "Tap or press Space to run", "A/D lane   W jump   S slide");
        if (state == S.OVER) msg(g, "Crashed! " + score() + " pts", "Tap to retry");
    }

    private void msg(GuiGraphics g, String a, String b) {
        Gfx.rrect(g, 16, 150, W - 32, 54, 12, 0xDD000000);
        Gfx.textC(g, a, W / 2f, 162, 0xFFFFFFFF, 1.0f, false);
        Gfx.textC(g, b, W / 2f, 180, 0xFF9AA3AD, 0.75f, false);
    }

    private void drawObj(GuiGraphics g, Obj o) {
        int cx = (int) laneX(o.lane), y = (int) o.y;
        switch (o.type) {
            case LOW -> {
                Gfx.rrect(g, cx - 17, y, 34, 10, 2, 0xFFFFC107);
                for (int i = 0; i < 34; i += 8) g.fill(cx - 17 + i, y, cx - 17 + i + 4, y + 10, 0xFF222222);
            }
            case HIGH -> {
                g.fill(cx - 18, y + 4, cx + 18, y + 14, 0x55000000);                 // shadow on the track
                g.fill(cx - 19, y - 2, cx - 15, y + 10, 0xFF7A2020);
                g.fill(cx + 15, y - 2, cx + 19, y + 10, 0xFF7A2020);
                Gfx.rrect(g, cx - 19, y - 4, 38, 8, 2, 0xFF5E7CE2);
            }
            case TRAIN -> {
                Gfx.rrect(g, cx - 18, y, 36, (int) o.len, 5, 0xFFC0392B);
                g.fill(cx - 14, y + 3, cx + 14, y + 8, 0xFFFFE08A);
                g.fill(cx - 14, y + (int) o.len - 10, cx + 14, y + (int) o.len - 5, 0xFF3A1210);
                g.fill(cx - 2, y + 10, cx + 2, y + (int) o.len - 12, 0xFFE8695C);
            }
            default -> {
                Gfx.circle(g, cx, y + 4, 4, 0xFFFFC400);
                Gfx.circle(g, cx, y + 4, 2, 0xFFFFE680);
            }
        }
    }

    private void drawRunner(GuiGraphics g) {
        int cx = (int) laneX;
        float jh = jumpT > 0 ? (float) Math.sin(Math.PI * (1 - jumpT / 0.6f)) * 24 : 0;
        Gfx.rrect(g, cx - 7, PY + 8, 14, 4, 2, 0x66000000);
        int y = PY - (int) jh;
        if (slideT > 0) {
            Gfx.rrect(g, cx - 9, y, 18, 8, 4, 0xFF4FE0FF);
            Gfx.circle(g, cx + 7, y + 3, 3, 0xFFFFD2A8);
        } else {
            Gfx.rrect(g, cx - 5, y - 6, 10, 14, 4, 0xFF4FE0FF);
            Gfx.circle(g, cx, y - 9, 4, 0xFFFFD2A8);
        }
    }

    private void act(int dx, int dy) {
        if (state != S.RUN) { start(); return; }
        if (dx < 0) lane = Math.max(0, lane - 1);
        if (dx > 0) lane = Math.min(2, lane + 1);
        if (dy < 0 && jumpT <= 0) { jumpT = 0.6f; slideT = 0; }
        if (dy > 0) { slideT = 0.55f; jumpT = 0; }
    }

    @Override
    public boolean click(int mx, int my, int b) {
        pressX = mx;
        pressY = my;
        pressed = true;
        return true;
    }

    @Override
    public void release(int mx, int my) {
        if (!pressed) return;
        pressed = false;
        int dx = mx - pressX, dy = my - pressY;
        if (Math.max(Math.abs(dx), Math.abs(dy)) < 12) act(0, state == S.RUN ? -1 : 0);
        else if (Math.abs(dx) > Math.abs(dy)) act(dx, 0);
        else act(0, dy);
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        switch (key) {
            case GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_LEFT -> act(-1, 0);
            case GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_RIGHT -> act(1, 0);
            case GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_SPACE -> act(0, state == S.RUN ? -1 : 0);
            case GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_DOWN -> act(0, 1);
            default -> { }
        }
    }
}
