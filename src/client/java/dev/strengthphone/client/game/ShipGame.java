package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** Ship Wrecked 3D: Battleship on a rolling 3D sea (perspective-projected) vs a hunt-and-target CPU. */
public class ShipGame extends App {
    private static final int N = 8;
    private static final int[] SIZES = {4, 3, 3, 2};
    private static final String[] NAMES = {"Carrier", "Cruiser", "Submarine", "Destroyer"};
    private static final int PX = 20, PY = 296, PC = 12;
    private static final double CELL = 0.5;
    private static final int FOG = 0xFF0B3A60;
    private final Gfx3D cam = new Gfx3D();
    private final float[][][] quads = new float[N][N][8];   // last frame's projected cell corners (for tapping)
    private int hoverR = -1, hoverC = -1;
    private int pointerX = -999, pointerY = -999;

    @Override public boolean usesKeys() { return false; }

    private final Random rnd = new Random();
    private int[][] enemy, mine;                 // 0 water, 1..4 ship id
    private boolean[][] enemyShot, myShot;       // shots fired AT that board
    private int[] enemyHits, myHits;
    private final ArrayDeque<int[]> queue = new ArrayDeque<>();
    private boolean playerTurn = true, over, playerWon;
    private float aiTimer;
    private String message = "Your turn. Tap enemy waters to fire.";
    private int shots, shotsTaken;

    public ShipGame(PhoneUI p) {
        super(p);
        newGame();
    }

    private void newGame() {
        enemy = place();
        mine = place();
        enemyShot = new boolean[N][N];
        myShot = new boolean[N][N];
        enemyHits = new int[5];
        myHits = new int[5];
        queue.clear();
        playerTurn = true;
        over = false;
        shots = 0;
        message = "Your turn. Tap enemy waters to fire.";
    }

    private int[][] place() {
        int[][] b = new int[N][N];
        for (int id = 1; id <= SIZES.length; id++) {
            int size = SIZES[id - 1];
            while (true) {
                boolean horiz = rnd.nextBoolean();
                int r = rnd.nextInt(horiz ? N : N - size + 1), c = rnd.nextInt(horiz ? N - size + 1 : N);
                boolean ok = true;
                for (int i = 0; i < size; i++) if (b[r + (horiz ? 0 : i)][c + (horiz ? i : 0)] != 0) ok = false;
                if (!ok) continue;
                for (int i = 0; i < size; i++) b[r + (horiz ? 0 : i)][c + (horiz ? i : 0)] = id;
                break;
            }
        }
        return b;
    }

    private int shipsLeft(int[] hits) {
        int n = 0;
        for (int i = 1; i <= SIZES.length; i++) if (hits[i] < SIZES[i - 1]) n++;
        return n;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFF06223A);
        if (!playerTurn && !over) {
            aiTimer -= dt;
            if (aiTimer <= 0) aiMove();
        }
        Gfx.text(g, "SHIP WRECKED 3D", 14, 30, 0xFF6FD0FF, 1.1f, false);
        List<String> lines = Gfx.wrap(message, W - 28, 0.8f);
        for (int i = 0; i < lines.size() && i < 2; i++) Gfx.text(g, lines.get(i), 14, 46 + i * 9, 0xFFFFFFFF, 0.8f, false);
        draw3D(g, mx, my);
        g.fill(0, 276, W, 292, 0xFF06223A);
        Gfx.text(g, "YOUR FLEET", PX, PY - 9, 0xFF6C9BC0, 0.65f, false);
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            int x = PX + c * PC, y = PY + r * PC;
            int col = mine[r][c] != 0 ? 0xFF8C96A8 : ((r + c) % 2 == 0 ? 0xFF1B5E94 : 0xFF1A5788);
            g.fill(x, y, x + PC - 1, y + PC - 1, col);
            if (myShot[r][c]) {
                if (mine[r][c] == 0) Gfx.circle(g, x + PC / 2, y + PC / 2, 1, 0xFFFFFFFF);
                else g.fill(x + 1, y + 1, x + PC - 2, y + PC - 2, 0xFFD83A2E);
            }
        }
        int sx = PX + N * PC + 14;
        Gfx.text(g, "Enemy ships: " + shipsLeft(enemyHits), sx, PY, 0xFFFFFFFF, 0.75f, false);
        Gfx.text(g, "Your ships: " + shipsLeft(myHits), sx, PY + 12, 0xFFFFFFFF, 0.75f, false);
        Gfx.text(g, "Shots: " + shots, sx, PY + 24, 0xFFFFFFFF, 0.75f, false);
        Gfx.text(g, "Best score: " + PhoneConfig.get().bestOf("shipwrecked"), sx, PY + 36, 0xFF8EC6E8, 0.7f, false);
        if (shots == 0 && !over) {
            Gfx.button(g, sx, PY + 52, 70, 16, "Shuffle fleet", 0xFF2A5C86, 0xFFFFFFFF, Gfx.in(mx, my, sx, PY + 52, 70, 16));
        }
        if (over) {
            Gfx.rrect(g, 20, 200, W - 40, 58, 12, 0xE6000000);
            Gfx.textC(g, playerWon ? "Victory!" : "Defeat", W / 2f, 208, playerWon ? 0xFF5BE17A : 0xFFFF6B6B, 1.4f, false);
            Gfx.button(g, W / 2 - 40, 232, 80, 18, "Play again", 0xFF0A84FF, 0xFFFFFFFF, Gfx.in(mx, my, W / 2 - 40, 232, 80, 18));
        }
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (over) {
            if (Gfx.in(mx, my, W / 2 - 40, 232, 80, 18)) newGame();
            return true;
        }
        int sx = PX + N * PC + 14;
        if (shots == 0 && Gfx.in(mx, my, sx, PY + 52, 70, 16)) {
            mine = place();
            return true;
        }
        if (!playerTurn) return true;
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            if (!enemyShot[r][c] && inQuad(quads[r][c], mx, my)) { fireAt(r, c); return true; }
        }
        return true;
    }


    private void draw3D(GuiGraphics g, int mx, int my) {
        pointerX = mx;
        pointerY = my;
        cam.set(0, 5.2, -1.2, 1.05, 225, W / 2.0, 168);
        cam.clipTop = 66;
        cam.clipBottom = 274;
        Gfx.rrectGrad(g, 0, 66, W, 208, 0, 0xFF0A3558, 0xFF0F5C8E);
        double t = System.currentTimeMillis() / 1000.0;
        hoverR = hoverC = -1;
        for (int r = N - 1; r >= 0; r--) {
            for (int c = 0; c < N; c++) {
                double x0 = -2 + c * CELL, x1 = x0 + CELL, z0 = r * CELL, z1 = z0 + CELL;
                // remember flat corners for picking
                float[] a = cam.p(x0, 0, z0), b = cam.p(x1, 0, z0), cc = cam.p(x1, 0, z1), d = cam.p(x0, 0, z1);
                if (a == null || b == null || cc == null || d == null) continue;
                float[] q = quads[r][c];
                q[0] = a[0]; q[1] = a[1]; q[2] = b[0]; q[3] = b[1]; q[4] = cc[0]; q[5] = cc[1]; q[6] = d[0]; q[7] = d[1];
                boolean hv = playerTurn && !over && !enemyShot[r][c] && inQuad(q, mx, my);
                if (hv) { hoverR = r; hoverC = c; }
                double w = 0.035 * Math.sin(t * 2.2 + r * 0.9 + c * 0.7);
                int base = (r + c) % 2 == 0 ? 0xFF1B76B8 : 0xFF1768A6;
                if (hv) base = 0xFF5AB4F0;
                base = Gfx3D.fog(base, FOG, r / (float) N * 0.45f);
                cam.quad(g, new double[]{x0, w, z0}, new double[]{x1, w, z0}, new double[]{x1, -w, z1}, new double[]{x0, -w, z1}, base);
                // a thin foam line on each cell edge
                cam.quad(g, new double[]{x0, w + 0.001, z0}, new double[]{x1, w + 0.001, z0}, new double[]{x1, w + 0.001, z0 + 0.025},
                        new double[]{x0, w + 0.001, z0 + 0.025}, 0x44FFFFFF);
            }
            for (int c = 0; c < N; c++) drawMarker(g, r, c, t);
        }
        // pointer / aim marker
        if (hoverR >= 0) {
            double x = -2 + (hoverC + 0.5) * CELL, z = (hoverR + 0.5) * CELL;
            cam.box(g, x - 0.04, x + 0.04, 0.0, 0.5 + 0.05 * Math.sin(t * 6), z - 0.04, z + 0.04, 0xAAFFD60A);
        }
    }

    private void drawMarker(GuiGraphics g, int r, int c, double t) {
        double x = -2 + (c + 0.5) * CELL, z = (r + 0.5) * CELL;
        double bob = 0.03 * Math.sin(t * 2.2 + r * 0.9 + c * 0.7);
        int id = enemy[r][c];
        boolean shot = enemyShot[r][c];
        if (shot && id != 0 && enemyHits[id] >= SIZES[id - 1]) {                 // sunk ship: show the hull
            int hull = new int[]{0xFF8A93A3, 0xFF9B7B55, 0xFF6F8F6F, 0xFFA05555}[id - 1];
            cam.box(g, x - 0.22, x + 0.22, bob, 0.24 + bob, z - 0.22, z + 0.22, hull);
            cam.box(g, x - 0.1, x + 0.1, 0.24 + bob, 0.34 + bob, z - 0.1, z + 0.1, Gfx3D.shade(hull, 0.8f));
            return;
        }
        if (shot && id != 0) {                                                   // hit, still afloat: burning
            cam.box(g, x - 0.2, x + 0.2, bob, 0.12 + bob, z - 0.2, z + 0.2, 0xFF5C1A14);
            double fl = 0.1 + 0.06 * Math.abs(Math.sin(t * 9 + r + c));
            cam.box(g, x - 0.09, x + 0.09, 0.12 + bob, 0.12 + bob + fl + 0.1, z - 0.09, z + 0.09, 0xFFFF7A1A);
            cam.box(g, x - 0.04, x + 0.04, 0.12 + bob, 0.12 + bob + fl, z - 0.04, z + 0.04, 0xFFFFD84A);
        } else if (shot) {                                                       // miss: splash
            double h = 0.05 + 0.04 * Math.abs(Math.sin(t * 4 + r * 3 + c));
            cam.box(g, x - 0.05, x + 0.05, bob, bob + h + 0.06, z - 0.05, z + 0.05, 0xFFFFFFFF);
            cam.box(g, x - 0.14, x + 0.14, bob, bob + 0.012, z - 0.14, z + 0.14, 0x99FFFFFF);
        }
    }

    private static boolean inQuad(float[] q, int px, int py) {
        boolean pos = false, neg = false;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            float cr = (q[j * 2] - q[i * 2]) * (py - q[i * 2 + 1]) - (q[j * 2 + 1] - q[i * 2 + 1]) * (px - q[i * 2]);
            if (cr > 0) pos = true; else if (cr < 0) neg = true;
        }
        return !(pos && neg);
    }

    private void fireAt(int r, int c) {
        if (enemyShot[r][c]) return;
        enemyShot[r][c] = true;
        shots++;
        int id = enemy[r][c];
        if (id == 0) message = "Miss! Enemy is aiming...";
        else {
            enemyHits[id]++;
            boolean sunk = enemyHits[id] >= SIZES[id - 1];
            message = sunk ? "You sank their " + NAMES[id - 1] + "!" : "Direct hit!";
            if (shipsLeft(enemyHits) == 0) {
                over = true;
                playerWon = true;
                message = "You sank the whole fleet in " + shots + " shots.";
                PhoneConfig.get().best("shipwrecked", Math.max(1, 65 - shots));
                return;
            }
        }
        playerTurn = false;
        aiTimer = 0.8f;
    }

    private void aiMove() {
        int[] t = null;
        while (!queue.isEmpty()) {
            int[] q = queue.pollFirst();
            if (!myShot[q[0]][q[1]]) { t = q; break; }
        }
        if (t == null) {
            List<int[]> parity = new ArrayList<>(), any = new ArrayList<>();
            for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) if (!myShot[r][c]) {
                any.add(new int[]{r, c});
                if ((r + c) % 2 == 0) parity.add(new int[]{r, c});
            }
            List<int[]> pool = parity.isEmpty() ? any : parity;
            t = pool.get(rnd.nextInt(pool.size()));
        }
        myShot[t[0]][t[1]] = true;
        int id = mine[t[0]][t[1]];
        if (id == 0) message = "Enemy missed. Your turn.";
        else {
            myHits[id]++;
            boolean sunk = myHits[id] >= SIZES[id - 1];
            message = sunk ? "Enemy sank your " + NAMES[id - 1] + "!" : "Enemy hit your ship! Your turn.";
            if (sunk) queue.clear();
            else {
                int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                List<int[]> n = new ArrayList<>();
                for (int[] dd : d) {
                    int r = t[0] + dd[0], c = t[1] + dd[1];
                    if (r >= 0 && c >= 0 && r < N && c < N && !myShot[r][c]) n.add(new int[]{r, c});
                }
                Collections.shuffle(n, rnd);
                for (int[] q : n) queue.addFirst(q);
            }
            if (shipsLeft(myHits) == 0) {
                over = true;
                playerWon = false;
                message = "Your fleet was destroyed.";
                return;
            }
        }
        playerTurn = true;
    }
}
