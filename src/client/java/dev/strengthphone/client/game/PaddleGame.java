package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

/** Pixel Paddle: neon portrait pong vs a CPU. Mouse/touch X, A/D or arrow keys. First to 7. */
public class PaddleGame extends App {
    private static final int L = 10, R = W - 10, TOPY = 44, BOTY = H - 30, PW = 40, PH = 6, WIN = 7;
    private final Random rnd = new Random();
    private enum S { READY, PLAY, OVER }
    private S state = S.READY;
    private float bx, by, vx, vy, speed, px = W / 2f, ax = W / 2f, aiErr;
    private int me, cpu, rally, bestRally;
    private boolean left, right;
    private float serveWait;
    private int dir = 1;

    public PaddleGame(PhoneScreen p) {
        super(p);
        serve();
    }

    private void serve() {
        bx = W / 2f;
        by = H / 2f;
        speed = 150;
        double a = (rnd.nextDouble() - 0.5) * 1.0;
        vx = (float) (Math.sin(a) * speed);
        vy = (float) (Math.cos(a) * speed) * dir;
        rally = 0;
        serveWait = 0.8f;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        update(dt, mx);
        g.fill(0, 0, W, H, 0xFF0B0B14);
        for (int x = L; x < R; x += 10) g.fill(x, H / 2, x + 5, H / 2 + 1, 0xFF2A2A44);
        g.fill(L - 2, TOPY, L - 1, BOTY, 0xFF22223A);
        g.fill(R + 1, TOPY, R + 2, BOTY, 0xFF22223A);
        Gfx.textC(g, String.valueOf(cpu), W / 2f, H / 2f - 60, 0xFF1E2A44, 4f, false);
        Gfx.textC(g, String.valueOf(me), W / 2f, H / 2f + 30, 0xFF3A1E3A, 4f, false);
        Gfx.rrect(g, (int) (ax - PW / 2f), TOPY + 12, PW, PH, 3, 0xFF4FE0FF);
        Gfx.rrect(g, (int) (px - PW / 2f), BOTY - 22, PW, PH, 3, 0xFFFF6B9D);
        Gfx.rrect(g, (int) bx - 3, (int) by - 3, 6, 6, 2, 0xFFFFFFFF);
        // HUD band (covers anything under the status bar)
        g.fill(0, 0, W, 34, 0xFF0B0B14);
        Gfx.text(g, "PIXEL PADDLE", 14, 32 - 6, 0xFF4FE0FF, 0.8f, false);
        Gfx.textR(g, "Rally " + rally + "  Best " + Math.max(bestRally, PhoneConfig.get().bestOf("pixelpaddle")), W - 14, 26, 0xFF8E8E9E, 0.7f);
        if (state == S.READY) msg(g, "Tap or press Space to serve", "Move: mouse, A/D or arrows");
        if (state == S.OVER) msg(g, me >= WIN ? "You win!" : "CPU wins", "Tap to play again  (" + me + " - " + cpu + ")");
    }

    private void msg(GuiGraphics g, String a, String b) {
        Gfx.rrect(g, 20, H / 2 - 26, W - 40, 52, 12, 0xDD000000);
        Gfx.textC(g, a, W / 2f, H / 2f - 14, 0xFFFFFFFF, 1.1f, false);
        Gfx.textC(g, b, W / 2f, H / 2f + 4, 0xFF8E8E9E, 0.75f, false);
    }

    private void update(float dt, int mx) {
        if (state != S.PLAY) return;
        float step = 260 * dt;
        if (left || right) px += (right ? step : 0) - (left ? step : 0);
        else if (mx >= 0 && mx <= W) px += Math.max(-700 * dt, Math.min(700 * dt, mx - px));
        px = Math.max(L + PW / 2f, Math.min(R - PW / 2f, px));

        float target = vy < 0 ? bx + aiErr : W / 2f;
        float aiSpeed = Math.min(165, 80 + rally * 6 + cpu * 8);
        ax += Math.max(-aiSpeed * dt, Math.min(aiSpeed * dt, target - ax));
        ax = Math.max(L + PW / 2f, Math.min(R - PW / 2f, ax));

        if (serveWait > 0) {
            serveWait -= dt;
            return;
        }
        for (int i = 0; i < 2; i++) {
            float d = dt / 2;
            bx += vx * d;
            by += vy * d;
            if (bx < L + 3) { bx = L + 3; vx = Math.abs(vx); }
            if (bx > R - 3) { bx = R - 3; vx = -Math.abs(vx); }
            float py = BOTY - 22, ay = TOPY + 12;
            if (vy > 0 && by + 3 >= py && by - 3 <= py + PH && Math.abs(bx - px) <= PW / 2f + 3) hit(px, false, py);
            else if (vy < 0 && by - 3 <= ay + PH && by + 3 >= ay && Math.abs(bx - ax) <= PW / 2f + 3) hit(ax, true, ay + PH + 4);
        }
        if (by > BOTY + 4) point(false);
        else if (by < TOPY - 4) point(true);
    }

    private void hit(float paddle, boolean fromCpu, float y) {
        float rel = Math.max(-1f, Math.min(1f, (bx - paddle) / (PW / 2f)));
        speed = Math.min(330, speed * 1.05f);
        double a = rel * 1.05;
        vx = (float) (Math.sin(a) * speed);
        vy = (float) (Math.cos(a) * speed) * (fromCpu ? 1 : -1);
        by = fromCpu ? y : y - 4;
        rally++;
        aiErr = (rnd.nextFloat() - 0.5f) * 26f;
        bestRally = Math.max(bestRally, rally);
        PhoneConfig.get().best("pixelpaddle", rally);
    }

    private void point(boolean playerScored) {
        if (playerScored) me++; else cpu++;
        dir = playerScored ? 1 : -1;
        if (me >= WIN || cpu >= WIN) state = S.OVER;
        else serve();
    }

    private void reset() {
        me = cpu = 0;
        serve();
        state = S.PLAY;
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (state == S.READY) state = S.PLAY;
        else if (state == S.OVER) reset();
        return true;
    }

    @Override
    public void key(int key, boolean down) {
        if (key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_LEFT) left = down;
        if (key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_RIGHT) right = down;
        if (down && key == GLFW.GLFW_KEY_SPACE) {
            if (state == S.READY) state = S.PLAY;
            else if (state == S.OVER) reset();
        }
    }
}
