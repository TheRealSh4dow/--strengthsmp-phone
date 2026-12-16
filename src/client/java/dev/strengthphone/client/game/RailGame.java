package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Rail Runners 3D: behind-the-runner 3D subway run. A/D or arrows (swipe) change lane, W/Up/Space jumps low barriers,
 * S/Down slides under gantries, trains must be dodged. Everything is perspective-projected by {@link Gfx3D}.
 */
public class RailGame extends App {
    private static final int LOW = 0, HIGH = 1, TRAIN = 2, COIN = 3;
    private static final double LANE = 0.62, FAR = 62;
    private static final int FOG = 0xFF7FA3C9, TOPY = 34;

    private static final class Obj {
        int lane, type;
        double z, len;
    }

    private final Random rnd = new Random();
    private final List<Obj> objs = new ArrayList<>();
    private final Gfx3D cam = new Gfx3D();
    private enum S { READY, RUN, OVER }
    private S state = S.READY;
    private int lane = 1, coins;
    private double px = 0, dist, speed, nextGap, jumpT, slideT, scroll;
    private int pressX, pressY;
    private boolean pressed;

    public RailGame(PhoneUI p) {
        super(p);
    }

    @Override public boolean usesKeys() { return true; }

    private static double laneX(int l) { return (l - 1) * LANE; }
    private int score() { return (int) (dist / 2) + coins * 10; }

    private void start() {
        objs.clear();
        state = S.RUN;
        lane = 1;
        px = 0;
        dist = 0;
        coins = 0;
        speed = 9;
        nextGap = 6;
        jumpT = slideT = 0;
    }

    private void spawnRow() {
        double z = FAR;
        double r = rnd.nextDouble();
        if (r < 0.35) add(rnd.nextInt(3), pick(), z);
        else if (r < 0.60) {
            int a = rnd.nextInt(3), b = (a + 1 + rnd.nextInt(2)) % 3;
            add(a, pick(), z);
            add(b, pick(), z);
        } else if (r < 0.80) {
            int l = rnd.nextInt(3);
            for (int i = 0; i < 6; i++) add(l, COIN, z + i * 1.1);
        } else {
            int t = rnd.nextBoolean() ? LOW : HIGH;
            for (int l = 0; l < 3; l++) add(l, t, z);
        }
    }

    private int pick() {
        double r = rnd.nextDouble();
        return r < 0.35 ? LOW : r < 0.6 ? HIGH : TRAIN;
    }

    private void add(int l, int type, double z) {
        Obj o = new Obj();
        o.lane = l;
        o.type = type;
        o.z = z;
        o.len = type == TRAIN ? 3 + rnd.nextInt(3) : type == COIN ? 0.2 : 0.3;
        objs.add(o);
    }

    private void update(float dt) {
        if (state != S.RUN) return;
        speed = Math.min(22, 9 + dist * 0.0007);
        double d = speed * dt;
        dist += d;
        scroll = (scroll + d) % 1.6;
        px += (laneX(lane) - px) * Math.min(1, dt * 14);
        jumpT = Math.max(0, jumpT - dt);
        slideT = Math.max(0, slideT - dt);
        nextGap -= d;
        if (nextGap <= 0) {
            spawnRow();
            nextGap = 9 + rnd.nextInt(6) + speed * 0.5;
        }
        double jh = jumpH();
        Iterator<Obj> it = objs.iterator();
        while (it.hasNext()) {
            Obj o = it.next();
            o.z -= d;
            if (o.z + o.len < -2.0) { it.remove(); continue; }
            if (Math.abs(px - laneX(o.lane)) > 0.28) continue;
            if (o.z + o.len < -0.25 || o.z > 0.25) continue;
            switch (o.type) {
                case COIN -> { coins++; it.remove(); }
                case LOW -> { if (jh < 0.3) crash(); }
                case HIGH -> { if (slideT <= 0) crash(); }
                default -> crash();
            }
            if (state != S.RUN) return;
        }
    }

    private double jumpH() {
        return jumpT > 0 ? Math.sin(Math.PI * (1 - jumpT / 0.65)) * 1.0 : 0;
    }

    private void crash() {
        state = S.OVER;
        PhoneConfig.get().best("railrunners", score());
        PhoneConfig.save();
    }

    private int fogged(int c, double z) {
        return Gfx3D.fog(c, FOG, (float) Math.pow(z / FAR, 1.4));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        update(dt);
        cam.set(px * 0.55, 1.7, -2.4, 0.22, 250, W / 2.0, 176);
        cam.clipTop = TOPY;
        cam.clipBottom = H - 4;
        int horizon = (int) (cam.cy - cam.f * Math.tan(cam.pitch));
        Gfx.rrectGrad(g, 0, 0, W, horizon + 1, 0, 0xFF2F5FA8, FOG);                  // sky
        g.fill(0, horizon, W, H, 0xFF3C7A4A);                                        // grass
        cam.flat(g, -40, 40, -2.2, FAR + 40, 0, 0xFF3C7A4A);
        // gravel bed + track surface
        cam.flat(g, -1.25, 1.25, -2.2, FAR + 40, 0.001, 0xFF5B5750);
        cam.flat(g, -0.98, 0.98, -2.2, FAR + 40, 0.002, 0xFF3A3D45);
        // ties and rails
        for (double z = -2.2 + (1.6 - scroll); z < FAR; z += 1.6) {
            cam.flat(g, -0.98, 0.98, z, z + 0.22, 0.004, fogged(0xFF5A4838, z));
        }
        for (int l = 0; l < 3; l++) for (int s = -1; s <= 1; s += 2) {
            double rx = laneX(l) + s * 0.2;
            cam.flat(g, rx - 0.025, rx + 0.025, -2.2, FAR + 20, 0.006, 0xFF9AA2AE);
        }
        // scenery: poles / trees either side, scrolling
        List<double[]> scenery = new ArrayList<>();
        for (double z = -2 + (3.2 - (scroll * 2 % 3.2)); z < FAR; z += 3.2) {
            scenery.add(new double[]{-1.9, z});
            scenery.add(new double[]{1.9, z + 1.6});
        }
        // collect drawables far -> near
        List<Object[]> draw = new ArrayList<>();
        for (double[] s : scenery) draw.add(new Object[]{s[1], s});
        for (Obj o : objs) draw.add(new Object[]{o.z, o});
        draw.add(new Object[]{0.0, this});
        draw.sort(Comparator.comparingDouble((Object[] a) -> (double) a[0]).reversed());
        for (Object[] d : draw) {
            if (d[1] instanceof Obj o) drawObj(g, o);
            else if (d[1] == this) drawRunner(g);
            else {
                double[] s = (double[]) d[1];
                double z = s[1];
                cam.box(g, s[0] - 0.12, s[0] + 0.12, 0, 1.6, z, z + 0.24, fogged(0xFF6B4A2B, z));
                cam.box(g, s[0] - 0.45, s[0] + 0.45, 1.2, 2.2, z - 0.2, z + 0.5, fogged(0xFF2E7D4A, z));
            }
        }
        // HUD band
        g.fill(0, 0, W, TOPY - 2, 0xFF0E1A14);
        Gfx.text(g, "RAIL RUNNERS 3D", 14, 28 - 6, 0xFFFFA24D, 0.8f, false);
        Gfx.textR(g, score() + " pts  coins " + coins + "  best " + PhoneConfig.get().bestOf("railrunners"), W - 14, 26, 0xFFFFFFFF, 0.62f);
        if (state == S.READY) msg(g, "Tap / Space / Enter to run", "A/D lane   W jump   S slide");
        if (state == S.OVER) msg(g, "Crashed! " + score() + " pts", "Tap or press Space to retry");
    }

    private void msg(GuiGraphics g, String a, String b) {
        Gfx.rrect(g, 16, 150, W - 32, 54, 12, 0xDD000000);
        Gfx.textC(g, a, W / 2f, 162, 0xFFFFFFFF, 0.95f, false);
        Gfx.textC(g, b, W / 2f, 180, 0xFF9AA3AD, 0.75f, false);
    }

    private void drawObj(GuiGraphics g, Obj o) {
        double x = laneX(o.lane), z = o.z;
        switch (o.type) {
            case LOW -> {
                cam.box(g, x - 0.26, x + 0.26, 0, 0.32, z, z + o.len, fogged(0xFFFFC107, z));
                cam.box(g, x - 0.27, x + 0.27, 0.1, 0.18, z - 0.01, z + o.len, fogged(0xFF222222, z));
            }
            case HIGH -> {
                cam.box(g, x - 0.28, x - 0.2, 0, 1.3, z, z + 0.2, fogged(0xFF7A2020, z));
                cam.box(g, x + 0.2, x + 0.28, 0, 1.3, z, z + 0.2, fogged(0xFF7A2020, z));
                cam.box(g, x - 0.28, x + 0.28, 0.85, 1.2, z - 0.02, z + 0.22, fogged(0xFF5E7CE2, z));
            }
            case TRAIN -> {
                cam.box(g, x - 0.27, x + 0.27, 0, 1.15, z, z + o.len, fogged(0xFFC0392B, z));
                cam.box(g, x - 0.21, x + 0.21, 0.62, 0.9, z - 0.01, z + 0.1, fogged(0xFFFFE08A, z));
                cam.box(g, x - 0.12, x + 0.12, 0.1, 0.2, z - 0.01, z + 0.1, fogged(0xFFFFF3B0, z));
            }
            default -> {
                double spin = 0.07 + 0.05 * Math.abs(Math.sin(dist * 0.9 + z));
                cam.box(g, x - spin, x + spin, 0.35, 0.65, z, z + 0.1, fogged(0xFFFFC400, z));
            }
        }
    }

    private void drawRunner(GuiGraphics g) {
        double jh = jumpH();
        // shadow
        cam.flat(g, px - 0.12, px + 0.12, -0.12, 0.12, 0.01, 0xFF23262C);
        if (slideT > 0) {
            cam.box(g, px - 0.13, px + 0.13, jh, jh + 0.24, -0.25, 0.25, 0xFF4FE0FF);
            cam.box(g, px - 0.07, px + 0.07, jh + 0.1, jh + 0.26, 0.2, 0.34, 0xFFFFD2A8);
        } else {
            cam.box(g, px - 0.12, px + 0.12, jh + 0.05, jh + 0.55, -0.1, 0.1, 0xFF4FE0FF);
            cam.box(g, px - 0.09, px + 0.09, jh + 0.55, jh + 0.75, -0.08, 0.08, 0xFFFFD2A8);
        }
    }

    private void act(int dx, int dy) {
        if (state != S.RUN) { start(); return; }
        if (dx < 0) lane = Math.max(0, lane - 1);
        if (dx > 0) lane = Math.min(2, lane + 1);
        if (dy < 0 && jumpT <= 0) { jumpT = 0.65f; slideT = 0; }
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
