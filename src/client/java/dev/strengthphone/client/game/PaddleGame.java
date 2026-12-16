package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

/** Pixel Paddle 3D: neon 3D pong on a glowing table, you at the near end. Mouse, A/D or arrows. First to 7. */
public class PaddleGame extends App {
    private static final double HW = 1.0, LEN = 4.2, PZ = 0.35, AZ = 3.85, PW = 0.54, R = 0.07;
    private static final int WIN = 7;
    private final Random rnd = new Random();
    private final Gfx3D cam = new Gfx3D();
    private enum S { READY, PLAY, OVER }
    private S state = S.READY;
    private double bx, bz, vx, vz, speed, px, ax, aiErr;
    private final double[][] trail = new double[7][2];
    private int me, cpu, rally, bestRally, dir = 1;
    private boolean left, right;
    private float serveWait;

    public PaddleGame(PhoneUI p) {
        super(p);
        serve();
    }

    @Override public boolean usesKeys() { return true; }

    private void serve() {
        bx = 0;
        bz = LEN / 2;
        speed = 1.9;
        double a = (rnd.nextDouble() - 0.5) * 0.9;
        vx = Math.sin(a) * speed;
        vz = Math.cos(a) * speed * dir;
        rally = 0;
        serveWait = 0.9f;
        for (double[] t : trail) { t[0] = bx; t[1] = bz; }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        update(dt, mx);
        cam.set(px * 0.25, 4.2, -2.0, 1.0, 340, W / 2.0, 250);
        cam.clipTop = 34;
        cam.clipBottom = 330;
        Gfx.rrectGrad(g, 0, 0, W, H, 0, 0xFF05050E, 0xFF140A2A);
        // table + glowing rails
        cam.flat(g, -HW - 0.12, HW + 0.12, -0.05, LEN + 0.05, -0.02, 0xFF1A1030);
        cam.flat(g, -HW, HW, 0, LEN, 0, 0xFF0F1F4A);
        for (double z = 0.2; z < LEN; z += 0.5) cam.flat(g, -0.02, 0.02, z, z + 0.25, 0.004, 0xFF2D4E9A);
        cam.flat(g, -HW, HW, LEN / 2 - 0.02, LEN / 2 + 0.02, 0.004, 0xFF3C66C8);
        cam.flat(g, -HW, -HW + 0.05, 0, LEN, 0.006, 0xFF4FE0FF);
        cam.flat(g, HW - 0.05, HW, 0, LEN, 0.006, 0xFFFF6B9D);
        cam.flat(g, -HW, HW, 0, 0.05, 0.006, 0xFFFF6B9D);
        cam.flat(g, -HW, HW, LEN - 0.05, LEN, 0.006, 0xFF4FE0FF);
        // far goal wall, then AI paddle / ball / player paddle (far -> near)
        cam.box(g, -HW - 0.08, HW + 0.08, 0, 0.14, LEN, LEN + 0.08, 0xFF2A2A55);
        if (bz > AZ) drawBall(g);
        cam.box(g, ax - PW / 2, ax + PW / 2, 0, 0.14, AZ, AZ + 0.08, 0xFF4FE0FF);
        if (bz <= AZ && bz >= PZ) drawBall(g);
        cam.box(g, px - PW / 2, px + PW / 2, 0, 0.14, PZ - 0.08, PZ, 0xFFFF6B9D);
        if (bz < PZ) drawBall(g);

        g.fill(0, 0, W, 32, 0xFF05050E);
        g.fill(0, 330, W, H, 0xFF05050E);
        Gfx.text(g, "PIXEL PADDLE 3D", 14, 26 - 6, 0xFF4FE0FF, 0.8f, false);
        Gfx.textR(g, "Rally " + rally + "  Best " + Math.max(bestRally, PhoneConfig.get().bestOf("pixelpaddle")), W - 14, 26, 0xFF8E8E9E, 0.65f);
        Gfx.textC(g, "CPU", 60, 342, 0xFF4FE0FF, 0.85f, false);
        Gfx.textC(g, "YOU", 140, 342, 0xFFFF6B9D, 0.85f, false);
        Gfx.textC(g, String.valueOf(cpu), 60, 354, 0xFFFFFFFF, 3.2f, false);
        Gfx.textC(g, String.valueOf(me), 140, 354, 0xFFFFFFFF, 3.2f, false);
        Gfx.textC(g, ":", W / 2f, 356, 0xFF666688, 2.5f, false);
        Gfx.textC(g, "Mouse / A D / arrows  -  first to " + WIN, W / 2f, 392, 0xFF6C6C8C, 0.65f, false);
        if (state == S.READY) msg(g, "Tap, Space or Enter to serve");
        if (state == S.OVER) msg(g, (me >= WIN ? "You win!" : "CPU wins") + "  Tap to replay");
    }

    private void drawBall(GuiGraphics g) {
        for (int i = trail.length - 1; i >= 0; i--) {
            int a = 25 + (trail.length - i) * 8;
            cam.ball(g, trail[i][0], 0.13, trail[i][1], R * (0.4 + 0.08 * (trail.length - i)), (a << 24) | 0xFFFFFF);
        }
        cam.flat(g, bx - 0.07, bx + 0.07, bz - 0.07, bz + 0.07, 0.008, 0xFF081020);       // shadow
        cam.ball(g, bx, 0.14, bz, R, 0xFFFFFFFF);
    }

    private void msg(GuiGraphics g, String a) {
        Gfx.rrect(g, 14, 190, W - 28, 28, 12, 0xDD000000);
        Gfx.textC(g, a, W / 2f, 200, 0xFFFFFFFF, 0.9f, false);
    }

    private void update(float dt, int mx) {
        if (state != S.PLAY) return;
        double step = 2.8 * dt;
        if (left || right) px += (right ? step : 0) - (left ? step : 0);
        else if (mx >= 0 && mx <= W) px += Math.max(-8 * dt, Math.min(8 * dt, (mx - W / 2.0) / 71.0 - px));
        px = Math.max(-HW + PW / 2, Math.min(HW - PW / 2, px));

        double target = vz > 0 ? bx + aiErr : 0;
        double aiSpeed = Math.min(2.1, 1.1 + rally * 0.07 + cpu * 0.1);
        ax += Math.max(-aiSpeed * dt, Math.min(aiSpeed * dt, target - ax));
        ax = Math.max(-HW + PW / 2, Math.min(HW - PW / 2, ax));

        if (serveWait > 0) { serveWait -= dt; return; }
        for (int i = trail.length - 1; i > 0; i--) { trail[i][0] = trail[i - 1][0]; trail[i][1] = trail[i - 1][1]; }
        trail[0][0] = bx;
        trail[0][1] = bz;
        for (int s = 0; s < 3; s++) {
            double d = dt / 3;
            bx += vx * d;
            bz += vz * d;
            if (bx < -HW + R) { bx = -HW + R; vx = Math.abs(vx); }
            if (bx > HW - R) { bx = HW - R; vx = -Math.abs(vx); }
            if (vz < 0 && bz - R <= PZ && bz > PZ - 0.2 && Math.abs(bx - px) <= PW / 2 + R) hit(px, +1, PZ + R);
            else if (vz > 0 && bz + R >= AZ && bz < AZ + 0.2 && Math.abs(bx - ax) <= PW / 2 + R) hit(ax, -1, AZ - R);
        }
        if (bz < -0.3) point(false);
        else if (bz > LEN + 0.3) point(true);
    }

    private void hit(double paddle, int outDir, double z) {
        double rel = Math.max(-1, Math.min(1, (bx - paddle) / (PW / 2)));
        speed = Math.min(4.2, speed * 1.05);
        double a = rel * 1.0;
        vx = Math.sin(a) * speed;
        vz = Math.cos(a) * speed * outDir;
        bz = z;
        rally++;
        aiErr = (rnd.nextDouble() - 0.5) * 0.35;
        bestRally = Math.max(bestRally, rally);
        PhoneConfig.get().best("pixelpaddle", rally);
    }

    private void point(boolean playerScored) {
        if (playerScored) me++; else cpu++;
        dir = playerScored ? -1 : 1;     // the loser's opponent serves toward the scorer's side
        if (me >= WIN || cpu >= WIN) state = S.OVER;
        else serve();
    }

    private void restart() {
        me = cpu = 0;
        dir = 1;
        serve();
        state = S.PLAY;
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (state == S.READY) state = S.PLAY;
        else if (state == S.OVER) restart();
        return true;
    }

    @Override
    public void key(int key, boolean down) {
        if (key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_LEFT) left = down;
        if (key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_RIGHT) right = down;
        if (down && (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER)) {
            if (state == S.READY) state = S.PLAY;
            else if (state == S.OVER) restart();
        }
    }
}
