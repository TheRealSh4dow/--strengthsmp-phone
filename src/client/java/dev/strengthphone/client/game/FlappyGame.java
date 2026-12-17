package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Flappy Wings: tap / Space / Up to flap through the pipes. */
public class FlappyGame extends App {
    private static final int GROUND = H - 50, TOPY = 34, GAP = 92, PW = 34;
    private final Random rnd = new Random();
    private final List<float[]> pipes = new ArrayList<>();      // {x, gapCenterY, scored}
    private float by = 200, vy, spawn, scroll;
    private int score;
    private enum S { READY, PLAY, OVER }
    private S state = S.READY;

    public FlappyGame(PhoneUI p) {
        super(p);
    }

    @Override public boolean usesKeys() { return true; }

    private void flap() {
        if (state == S.OVER) { reset(); return; }
        state = S.PLAY;
        vy = -190;
    }

    private void reset() {
        pipes.clear();
        by = 200;
        vy = 0;
        score = 0;
        spawn = 0.6f;
        state = S.READY;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        if (state == S.PLAY) {
            vy += 560 * dt;
            by += vy * dt;
            scroll = (scroll + 85 * dt) % 24;
            spawn -= dt;
            if (spawn <= 0) {
                spawn = 1.5f;
                pipes.add(new float[]{W + 10, TOPY + 60 + rnd.nextInt(GROUND - TOPY - 120), 0});
            }
            for (float[] p : pipes) {
                p[0] -= 85 * dt;
                if (p[2] == 0 && p[0] + PW < 56) { p[2] = 1; score++; PhoneConfig.get().best("flappy", score); }
                if (56 + 7 > p[0] && 56 - 7 < p[0] + PW && (by - 6 < p[1] - GAP / 2f || by + 6 > p[1] + GAP / 2f)) state = S.OVER;
            }
            pipes.removeIf(p -> p[0] < -PW - 4);
            if (by + 7 > GROUND || by - 7 < TOPY) state = S.OVER;
        }
        Gfx.rrectGrad(g, 0, 0, W, GROUND, 0, 0xFF2A1458, 0xFFB57BFF);
        Gfx.circle(g, 150, 90, 14, 0x66FFFFFF);
        for (float[] p : pipes) {
            int x = (int) p[0], gt = (int) (p[1] - GAP / 2f), gb = (int) (p[1] + GAP / 2f);
            g.fill(x, TOPY, x + PW, gt, 0xFF2E9E5B);
            g.fill(x - 2, gt - 10, x + PW + 2, gt, 0xFF3CC472);
            g.fill(x, gb, x + PW, GROUND, 0xFF2E9E5B);
            g.fill(x - 2, gb, x + PW + 2, gb + 10, 0xFF3CC472);
        }
        g.fill(0, GROUND, W, H, 0xFF4A3A2A);
        for (int x = -24; x < W; x += 24) g.fill(x + (int) -scroll + 24, GROUND, x + (int) -scroll + 36, GROUND + 6, 0xFF6B8E3A);
        // bird
        int bx = 56, byi = (int) by;
        Gfx.circle(g, bx, byi, 8, 0xFFFFD60A);
        Gfx.rrect(g, bx - 8, byi - 1 + (state == S.PLAY && vy < 0 ? -3 : 2), 8, 5, 2, 0xFFFFA000);
        Gfx.circle(g, bx + 3, byi - 3, 2, 0xFFFFFFFF);
        g.fill(bx + 3, byi - 3, bx + 4, byi - 2, 0xFF000000);
        Gfx.rrect(g, bx + 6, byi, 6, 3, 1, 0xFFFF6B00);
        g.fill(0, 0, W, TOPY, 0xFF0B0714);
        Gfx.text(g, "FLAPPY WINGS", 14, 28 - 6, 0xFFFFD60A, 0.8f, false);
        Gfx.textR(g, "Best " + PhoneConfig.get().bestOf("flappy"), W - 14, 26, 0xFF9A90B8, 0.7f);
        Gfx.textC(g, String.valueOf(score), W / 2f, 54, 0xFFFFFFFF, 2.6f, true);
        if (state == S.READY) Gfx.textC(g, "Tap / Space to flap", W / 2f, 300, 0xFFFFFFFF, 0.9f, true);
        if (state == S.OVER) {
            Gfx.rrect(g, 24, 170, W - 48, 40, 12, 0xDD000000);
            Gfx.textC(g, "Crashed! Score " + score, W / 2f, 180, 0xFFFFFFFF, 1.0f, false);
            Gfx.textC(g, "Tap to retry", W / 2f, 195, 0xFF9A90B8, 0.8f, false);
        }
    }

    @Override public boolean click(int mx, int my, int b) { flap(); return true; }

    @Override
    public void key(int key, boolean down) {
        if (down && (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W || key == GLFW.GLFW_KEY_ENTER)) flap();
    }
}
