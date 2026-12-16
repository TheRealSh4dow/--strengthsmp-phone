package dev.strengthphone.client.game;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;

/** Ship Wrecked: Battleship on an 8x8 grid against a hunt-and-target CPU. */
public class ShipGame extends App {
    private static final int N = 8;
    private static final int[] SIZES = {4, 3, 3, 2};
    private static final String[] NAMES = {"Carrier", "Cruiser", "Submarine", "Destroyer"};
    private static final int EX = 20, EY = 92, EC = 20, PX = 20, PY = 286, PC = 12;

    private final Random rnd = new Random();
    private int[][] enemy, mine;                 // 0 water, 1..4 ship id
    private boolean[][] enemyShot, myShot;       // shots fired AT that board
    private int[] enemyHits, myHits;
    private final ArrayDeque<int[]> queue = new ArrayDeque<>();
    private boolean playerTurn = true, over, playerWon;
    private float aiTimer;
    private String message = "Your turn. Tap enemy waters to fire.";
    private int shots, shotsTaken;

    public ShipGame(PhoneScreen p) {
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
        Gfx.text(g, "SHIP WRECKED", 14, 30, 0xFF6FD0FF, 1.1f, false);
        List<String> lines = Gfx.wrap(message, W - 28, 0.8f);
        for (int i = 0; i < lines.size() && i < 2; i++) Gfx.text(g, lines.get(i), 14, 50 + i * 10, 0xFFFFFFFF, 0.8f, false);
        Gfx.text(g, "ENEMY WATERS", EX, EY - 10, 0xFF6C9BC0, 0.65f, false);

        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            int x = EX + c * EC, y = EY + r * EC;
            boolean hv = playerTurn && !over && !enemyShot[r][c] && Gfx.in(mx, my, x, y, EC, EC);
            int water = hv ? 0xFF3A86C8 : ((r + c) % 2 == 0 ? 0xFF1B5E94 : 0xFF1A5788);
            g.fill(x, y, x + EC - 1, y + EC - 1, water);
            if (enemyShot[r][c]) {
                int id = enemy[r][c];
                if (id == 0) Gfx.circle(g, x + EC / 2, y + EC / 2, 2, 0xFFFFFFFF);
                else {
                    boolean sunk = enemyHits[id] >= SIZES[id - 1];
                    g.fill(x, y, x + EC - 1, y + EC - 1, sunk ? 0xFF6E1414 : 0xFFD83A2E);
                    Gfx.line(g, x + 5, y + 5, x + EC - 6, y + EC - 6, 0xFFFFFFFF, 2);
                    Gfx.line(g, x + 5, y + EC - 6, x + EC - 6, y + 5, 0xFFFFFFFF, 2);
                }
            }
        }
        Gfx.text(g, "YOUR FLEET", PX, PY - 10, 0xFF6C9BC0, 0.65f, false);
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
        int c = (mx - EX) / EC, r = (my - EY) / EC;
        if (mx < EX || my < EY || c < 0 || c >= N || r < 0 || r >= N || enemyShot[r][c]) return true;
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
                return true;
            }
        }
        playerTurn = false;
        aiTimer = 0.7f;
        return true;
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
