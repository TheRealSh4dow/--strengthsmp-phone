package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

/** 2048: slide and merge tiles. Arrows/WASD/swipe. */
public class Game2048 extends App {
    private static final int[] COLORS = {0xFF241440, 0xFF3A2466, 0xFF4F2F8A, 0xFF6338B0, 0xFF7B2FF7, 0xFF9B4DFF, 0xFFB57BFF,
            0xFFD16FFF, 0xFFFF6BD6, 0xFFFF4A8A, 0xFFFFB300, 0xFFFFD60A};
    private final int[][] grid = new int[4][4];
    private final Random rnd = new Random();
    private int score;
    private boolean over;
    private int pressX, pressY;
    private boolean pressed;

    public Game2048(PhoneUI p) {
        super(p);
        newGame();
    }

    @Override public boolean usesKeys() { return true; }

    private void newGame() {
        for (int[] r : grid) java.util.Arrays.fill(r, 0);
        score = 0;
        over = false;
        spawn();
        spawn();
    }

    private void spawn() {
        int free = 0;
        for (int[] r : grid) for (int v : r) if (v == 0) free++;
        if (free == 0) return;
        int n = rnd.nextInt(free);
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) if (grid[r][c] == 0 && n-- == 0) { grid[r][c] = rnd.nextInt(10) == 0 ? 4 : 2; return; }
    }

    /** dir: 0 left, 1 right, 2 up, 3 down. */
    private void move(int dir) {
        if (over) return;
        boolean moved = false;
        for (int i = 0; i < 4; i++) {
            int[] line = new int[4];
            for (int j = 0; j < 4; j++) line[j] = dir == 0 ? grid[i][j] : dir == 1 ? grid[i][3 - j] : dir == 2 ? grid[j][i] : grid[3 - j][i];
            int[] out = new int[4];
            int k = 0;
            boolean merged = false;
            for (int v : line) {
                if (v == 0) continue;
                if (k > 0 && out[k - 1] == v && !merged) { out[k - 1] *= 2; score += out[k - 1]; merged = true; }
                else { out[k++] = v; merged = false; }
            }
            for (int j = 0; j < 4; j++) {
                int old = dir == 0 ? grid[i][j] : dir == 1 ? grid[i][3 - j] : dir == 2 ? grid[j][i] : grid[3 - j][i];
                if (old != out[j]) moved = true;
                if (dir == 0) grid[i][j] = out[j]; else if (dir == 1) grid[i][3 - j] = out[j];
                else if (dir == 2) grid[j][i] = out[j]; else grid[3 - j][i] = out[j];
            }
        }
        if (moved) {
            spawn();
            PhoneConfig.get().best("game2048", score);
            if (!canMove()) over = true;
        }
    }

    private boolean canMove() {
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) {
            if (grid[r][c] == 0) return true;
            if (c < 3 && grid[r][c] == grid[r][c + 1]) return true;
            if (r < 3 && grid[r][c] == grid[r + 1][c]) return true;
        }
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFF0B0714);
        Gfx.text(g, "2048", 14, 30, 0xFFFFD60A, 1.6f, false);
        Gfx.textR(g, "Score " + score, W - 14, 30, 0xFFFFFFFF, 0.8f);
        Gfx.textR(g, "Best " + PhoneConfig.get().bestOf("game2048"), W - 14, 42, 0xFF9A90B8, 0.7f);
        Gfx.button(g, 14, 58, 70, 16, "New game", 0xFF8B3DFF, 0xFFFFFFFF, Gfx.in(mx, my, 14, 58, 70, 16));
        Gfx.rrect(g, 8, 110, 184, 184, 10, 0xFF1C1236);
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) {
            int v = grid[r][c], x = 12 + c * 45, y = 114 + r * 45;
            int idx = v == 0 ? 0 : Math.min(COLORS.length - 1, Integer.numberOfTrailingZeros(v));
            Gfx.rrect(g, x, y, 41, 41, 8, v == 0 ? 0xFF2A1A48 : COLORS[idx]);
            if (v != 0) Gfx.textC(g, String.valueOf(v), x + 20.5f, y + 16, 0xFFFFFFFF, v >= 1000 ? 0.9f : v >= 100 ? 1.1f : 1.4f, false);
        }
        Gfx.textC(g, "Arrows / WASD / swipe to slide", W / 2f, 306, 0xFF6F6590, 0.7f, false);
        if (over) {
            Gfx.rrect(g, 20, 180, W - 40, 40, 12, 0xDD000000);
            Gfx.textC(g, "No moves left!", W / 2f, 190, 0xFFFF6B6B, 1.1f, false);
            Gfx.textC(g, "Press New game", W / 2f, 205, 0xFF9A90B8, 0.8f, false);
        }
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (Gfx.in(mx, my, 14, 58, 70, 16)) { newGame(); return true; }
        pressX = mx; pressY = my; pressed = true;
        return true;
    }

    @Override
    public void release(int mx, int my) {
        if (!pressed) return;
        pressed = false;
        int dx = mx - pressX, dy = my - pressY;
        if (Math.max(Math.abs(dx), Math.abs(dy)) < 12) return;
        if (Math.abs(dx) > Math.abs(dy)) move(dx > 0 ? 1 : 0); else move(dy > 0 ? 3 : 2);
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> move(0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> move(1);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(2);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(3);
            default -> { }
        }
    }
}
