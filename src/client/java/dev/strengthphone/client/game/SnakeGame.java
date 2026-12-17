package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Random;

/** Snake: arrows/WASD/swipe. Eat to grow, don't hit walls or yourself. */
public class SnakeGame extends App {
    private static final int COLS = 15, ROWS = 18, CELL = 12, OX = 10, OY = 100;
    private final Random rnd = new Random();
    private final ArrayDeque<int[]> body = new ArrayDeque<>();
    private int dx = 1, dy = 0, ndx = 1, ndy = 0, fx, fy, score;
    private float acc;
    private enum S { READY, PLAY, OVER }
    private S state = S.READY;
    private int pressX, pressY;
    private boolean pressed;

    public SnakeGame(PhoneUI p) {
        super(p);
        reset();
        state = S.READY;
    }

    @Override public boolean usesKeys() { return true; }

    private void reset() {
        body.clear();
        for (int i = 3; i >= 0; i--) body.addLast(new int[]{4 + i, ROWS / 2});   // head is first
        dx = ndx = 1;
        dy = ndy = 0;
        score = 0;
        acc = 0;
        food();
    }

    private void food() {
        do { fx = rnd.nextInt(COLS); fy = rnd.nextInt(ROWS); } while (on(fx, fy));
    }

    private boolean on(int x, int y) {
        for (int[] b : body) if (b[0] == x && b[1] == y) return true;
        return false;
    }

    private void step() {
        dx = ndx;
        dy = ndy;
        int[] h = body.peekFirst();
        int nx = h[0] + dx, ny = h[1] + dy;
        boolean grow = nx == fx && ny == fy;
        if (nx < 0 || ny < 0 || nx >= COLS || ny >= ROWS) { over(); return; }
        if (!grow) body.pollLast();
        if (on(nx, ny)) { over(); return; }
        body.addFirst(new int[]{nx, ny});
        if (grow) { score++; food(); }
    }

    private void over() {
        state = S.OVER;
        PhoneConfig.get().best("snake", score);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        if (state == S.PLAY) {
            acc += dt;
            float iv = Math.max(0.07f, 0.17f - score * 0.004f);
            while (acc >= iv && state == S.PLAY) { acc -= iv; step(); }
        }
        g.fill(0, 0, W, H, 0xFF0B0714);
        Gfx.text(g, "SNAKE", 14, 32, 0xFF8B3DFF, 1.2f, false);
        Gfx.textR(g, "Score " + score + "   Best " + PhoneConfig.get().bestOf("snake"), W - 14, 36, 0xFFFFFFFF, 0.75f);
        Gfx.rrect(g, OX - 3, OY - 3, COLS * CELL + 6, ROWS * CELL + 6, 6, 0xFF1C1236);
        g.fill(OX, OY, OX + COLS * CELL, OY + ROWS * CELL, 0xFF120A24);
        Gfx.circle(g, OX + fx * CELL + CELL / 2, OY + fy * CELL + CELL / 2, 4, 0xFFFF4A6A);
        boolean head = true;
        for (int[] b : body) {
            Gfx.rrect(g, OX + b[0] * CELL + 1, OY + b[1] * CELL + 1, CELL - 2, CELL - 2, 3, head ? 0xFFB57BFF : 0xFF7B2FF7);
            head = false;
        }
        if (state == S.READY) msg(g, "Tap or press Space to start");
        if (state == S.OVER) msg(g, "Game over: " + score + "  Tap to retry");
    }

    private void msg(GuiGraphics g, String s) {
        Gfx.rrect(g, 14, 190, W - 28, 28, 12, 0xDD000000);
        Gfx.textC(g, s, W / 2f, 200, 0xFFFFFFFF, 0.9f, false);
    }

    private void turn(int x, int y) {
        if (state != S.PLAY) { start(); return; }
        if (x != 0 && dx == 0) { ndx = x; ndy = 0; }
        if (y != 0 && dy == 0) { ndx = 0; ndy = y; }
    }

    private void start() {
        if (state == S.OVER) reset();
        state = S.PLAY;
    }

    @Override
    public boolean click(int mx, int my, int b) {
        pressX = mx; pressY = my; pressed = true;
        return true;
    }

    @Override
    public void release(int mx, int my) {
        if (!pressed) return;
        pressed = false;
        int ddx = mx - pressX, ddy = my - pressY;
        if (Math.max(Math.abs(ddx), Math.abs(ddy)) < 12) { if (state != S.PLAY) start(); }
        else if (Math.abs(ddx) > Math.abs(ddy)) turn(ddx > 0 ? 1 : -1, 0);
        else turn(0, ddy > 0 ? 1 : -1);
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> turn(-1, 0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> turn(1, 0);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> turn(0, -1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> turn(0, 1);
            case GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_ENTER -> { if (state != S.PLAY) start(); }
            default -> { }
        }
    }
}
