package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

/** Minesweeper 9x9, 10 mines. Tap to reveal; use the Flag button (or right-click) to flag. First tap is always safe. */
public class MinesweeperGame extends App {
    private static final int N = 9, MINES = 10, CS = 20, OX = 10, OY = 120;
    private static final int[] NUM = {0, 0xFF6EA8FF, 0xFF5BE17A, 0xFFFF6B6B, 0xFFB57BFF, 0xFFFFA24D, 0xFF4FE0FF, 0xFFFFFFFF, 0xFF9A90B8};
    private final boolean[][] mine = new boolean[N][N], open = new boolean[N][N], flag = new boolean[N][N];
    private final Random rnd = new Random();
    private boolean placed, flagMode, over, won;
    private long start, end;

    public MinesweeperGame(PhoneUI p) {
        super(p);
    }

    private void reset() {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) mine[r][c] = open[r][c] = flag[r][c] = false;
        placed = over = won = false;
    }

    private void place(int sr, int sc) {
        int n = 0;
        while (n < MINES) {
            int r = rnd.nextInt(N), c = rnd.nextInt(N);
            if (mine[r][c] || (Math.abs(r - sr) <= 1 && Math.abs(c - sc) <= 1)) continue;
            mine[r][c] = true;
            n++;
        }
        placed = true;
        start = System.currentTimeMillis();
    }

    private int around(int r, int c) {
        int n = 0;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int rr = r + dr, cc = c + dc;
            if (rr >= 0 && cc >= 0 && rr < N && cc < N && mine[rr][cc]) n++;
        }
        return n;
    }

    private void reveal(int r, int c) {
        if (r < 0 || c < 0 || r >= N || c >= N || open[r][c] || flag[r][c]) return;
        open[r][c] = true;
        if (mine[r][c]) { over = true; end = System.currentTimeMillis(); return; }
        if (around(r, c) == 0) for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) reveal(r + dr, c + dc);
    }

    private void checkWin() {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) if (!mine[r][c] && !open[r][c]) return;
        won = over = true;
        end = System.currentTimeMillis();
        PhoneConfig.get().best("minesweeper", Math.max(1, 999 - (int) ((end - start) / 1000)));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFF0B0714);
        Gfx.text(g, "MINESWEEPER", 14, 32, 0xFF8B3DFF, 1.1f, false);
        int flags = 0;
        for (boolean[] row : flag) for (boolean f : row) if (f) flags++;
        long t = placed ? ((over ? end : System.currentTimeMillis()) - start) / 1000 : 0;
        Gfx.text(g, "Mines " + (MINES - flags), 14, 62, 0xFFFFFFFF, 0.9f, false);
        Gfx.textR(g, "Time " + t, W - 14, 62, 0xFFFFFFFF, 0.9f);
        Gfx.button(g, 14, 82, 80, 18, flagMode ? "Flag: ON" : "Flag: OFF", flagMode ? 0xFFFF4A6A : 0xFF241440, 0xFFFFFFFF, Gfx.in(mx, my, 14, 82, 80, 18));
        Gfx.button(g, W - 94, 82, 80, 18, "New game", 0xFF8B3DFF, 0xFFFFFFFF, Gfx.in(mx, my, W - 94, 82, 80, 18));
        Gfx.rrect(g, OX - 4, OY - 4, N * CS + 8, N * CS + 8, 8, 0xFF1C1236);
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            int x = OX + c * CS, y = OY + r * CS;
            boolean show = open[r][c] || (over && mine[r][c]);
            g.fill(x, y, x + CS - 1, y + CS - 1, show ? 0xFF241440 : 0xFF4F2F8A);
            if (!show) g.fill(x, y, x + CS - 1, y + 1, 0xFF7B52C0);
            if (open[r][c] && !mine[r][c]) {
                int n = around(r, c);
                if (n > 0) Gfx.textC(g, String.valueOf(n), x + 9.5f, y + 6, NUM[n], 1.0f, false);
            } else if (over && mine[r][c]) Gfx.circle(g, x + 9, y + 9, 5, open[r][c] ? 0xFFFF3B30 : 0xFFFFFFFF);
            else if (flag[r][c]) {
                g.fill(x + 9, y + 4, x + 11, y + 15, 0xFFFFFFFF);
                g.fill(x + 5, y + 4, x + 10, y + 9, 0xFFFF4A6A);
            }
        }
        if (over) Gfx.textC(g, won ? "You cleared it!" : "Boom! Game over", W / 2f, OY + N * CS + 16, won ? 0xFF5BE17A : 0xFFFF6B6B, 1.1f, false);
        else Gfx.textC(g, flagMode ? "Tap to place flags" : "Tap a square to reveal", W / 2f, OY + N * CS + 16, 0xFF9A90B8, 0.8f, false);
        Gfx.textC(g, "Best (fastest) score: " + PhoneConfig.get().bestOf("minesweeper"), W / 2f, OY + N * CS + 32, 0xFF6F6590, 0.7f, false);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (Gfx.in(mx, my, 14, 82, 80, 18)) { flagMode = !flagMode; return true; }
        if (Gfx.in(mx, my, W - 94, 82, 80, 18)) { reset(); return true; }
        if (over) return true;
        int c = (mx - OX) / CS, r = (my - OY) / CS;
        if (mx < OX || my < OY || r < 0 || c < 0 || r >= N || c >= N) return true;
        if (flagMode || b == 1) { if (!open[r][c]) flag[r][c] = !flag[r][c]; }
        else {
            if (!placed) place(r, c);
            reveal(r, c);
            checkWin();
        }
        return true;
    }
}
