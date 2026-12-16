package dev.strengthphone.client.ui;

import dev.strengthphone.client.CallState;
import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.StrengthPhoneClient;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** The phone shell: bezel, status bar, home screen, dock, home indicator, app transitions. */
public class PhoneScreen extends Screen {
    public static final int W = App.W, H = App.H;
    private static final int[][] WALLPAPERS = {
            {0xFF2B1055, 0xFFE0647A}, {0xFF0F2027, 0xFF2C9DC9}, {0xFF0B3D2E, 0xFF6BA368},
            {0xFF0A0A12, 0xFF2E2E5E}, {0xFF3A0A0A, 0xFFE03A3A}};
    private static final String[] DOCK = {"contacts", "facetime", "camera", "clock"};

    private record HomeEntry(AppInfo info, int x, int y) {}

    private final List<HomeEntry> home = new ArrayList<>();
    private float open = 0f, appAnim = 0f;
    private boolean closingApp, firstInit = true;
    private App app;
    private float icx = W / 2f, icy = H / 2f;
    private long last = System.nanoTime();
    private float k = 1f, cx, cy;

    public PhoneScreen() {
        super(Component.literal("Phone"));
    }

    @Override
    protected void init() {
        if (firstInit) {
            firstInit = false;
            if (CallState.phase != CallState.Phase.IDLE) launch(Apps.get("facetime"), W / 2, H / 2);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false; // the world keeps running: this is a phone, not a menu
    }

    // ---- app control -------------------------------------------------------------------------------------------

    public void launch(AppInfo info, int x, int y) {
        if (info == null) return;
        app = info.create(this);
        appAnim = 0f;
        closingApp = false;
        icx = x;
        icy = y;
        click();
    }

    public void launchId(String id) {
        launch(Apps.get(id), W / 2, H / 2);
    }

    public void goHome() {
        if (app != null) closingApp = true;
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4f));
    }

    // ---- rendering ---------------------------------------------------------------------------------------------

    private static float ease(float t) {
        float u = 1 - Math.max(0, Math.min(1, t));
        return 1 - u * u * u;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        open = Math.min(1f, open + dt * 4.5f);
        if (app != null) {
            if (closingApp) {
                appAnim -= dt * 5f;
                if (appAnim <= 0) {
                    app.onClose();
                    app = null;
                    closingApp = false;
                    appAnim = 0;
                }
            } else appAnim = Math.min(1f, appAnim + dt * 5f);
        }
        PhoneConfig.get().drain(dt);

        float e = ease(open);
        g.fill(0, 0, width, height, ((int) (120 * e)) << 24);
        float s = Math.min(1.5f, (height - 14f) / (H + 14f));
        k = s * (0.9f + 0.1f * e);
        cx = width / 2f;
        cy = height / 2f + (1 - e) * height * 0.3f;

        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(k, k);
        g.pose().translate(-W / 2f, -H / 2f);
        drawPhone(g, lx(mouseX), ly(mouseY), dt);
        g.pose().popMatrix();
    }

    private int lx(double mx) { return (int) Math.floor((mx - cx) / k + W / 2.0); }
    private int ly(double my) { return (int) Math.floor((my - cy) / k + H / 2.0); }

    private void drawPhone(GuiGraphics g, int mx, int my, float dt) {
        // titanium rim + black bezel + side buttons
        Gfx.rrect(g, -8, -8, W + 16, H + 16, 33, 0xFF55555A);
        Gfx.rrect(g, -6, -6, W + 12, H + 12, 31, 0xFF000000);
        g.fill(-10, 70, -8, 92, 0xFF55555A);
        g.fill(-10, 104, -8, 134, 0xFF55555A);
        g.fill(-10, 142, -8, 172, 0xFF55555A);
        g.fill(W + 8, 118, W + 10, 168, 0xFF55555A);

        boolean appFull = app != null && !closingApp && appAnim >= 1f;
        boolean see = appFull && app.transparent();
        boolean interactive = open >= 0.9f;

        if (!appFull) {
            int[] wp = WALLPAPERS[PhoneConfig.get().wallpaper % WALLPAPERS.length];
            Gfx.rrectGrad(g, 0, 0, W, H, 24, wp[0], wp[1]);
            drawHome(g, interactive ? mx : -999, interactive ? my : -999);
        }
        if (app != null) {
            float t = ease(appAnim);
            g.pose().pushMatrix();
            g.pose().translate(icx + (W / 2f - icx) * t, icy + (H / 2f - icy) * t);
            float sc = 0.15f + 0.85f * t;
            g.pose().scale(sc, sc);
            g.pose().translate(-W / 2f, -H / 2f);
            app.render(g, appFull && interactive ? mx : -999, appFull && interactive ? my : -999, dt);
            g.pose().popMatrix();
        }

        boolean light = app == null || appAnim < 0.5f || app.lightStatus();
        if (CallState.phase == CallState.Phase.INCOMING && !(app != null && appAnim > 0.9f && isFaceTime())) {
            drawBanner(g, mx, my);
        }
        statusBar(g, light);
        int ic = see ? 0xFFFFFFFF : (light ? 0xFFFFFFFF : 0xFF000000);
        Gfx.rrect(g, W / 2 - 34, H - 11, 68, 4, 2, ic);
        corners(g, 24, 0xFF000000);
    }

    private boolean isFaceTime() {
        return app instanceof dev.strengthphone.client.app.FaceTimeApp;
    }

    private void corners(GuiGraphics g, int r, int c) {
        for (int j = 0; j < r; j++) {
            double d = r - j - 0.5;
            int in = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
            g.fill(0, j, in, j + 1, c);
            g.fill(W - in, j, W, j + 1, c);
            g.fill(0, H - 1 - j, in, H - j, c);
            g.fill(W - in, H - 1 - j, W, H - j, c);
        }
    }

    private void drawBanner(GuiGraphics g, int mx, int my) {
        Gfx.rrect(g, 10, 30, W - 20, 34, 12, 0xF0202024);
        PlayerInfo pi = peerInfo();
        Gfx.avatar(g, CallState.peerName, pi, 16, 35, 24);
        Gfx.text(g, CallState.peerName, 46, 37, 0xFFFFFFFF, 0.9f, false);
        Gfx.text(g, "FaceTime - tap to answer", 46, 49, 0xFF8EE08E, 0.75f, false);
    }

    public static PlayerInfo peerInfo() {
        var conn = Minecraft.getInstance().getConnection();
        return conn != null && CallState.peerId != null ? conn.getPlayerInfo(CallState.peerId) : null;
    }

    private void statusBar(GuiGraphics g, boolean light) {
        PhoneConfig cfg = PhoneConfig.get();
        int c = light ? 0xFFFFFFFF : 0xFF000000;
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern(cfg.use24h ? "HH:mm" : "h:mm"));
        Gfx.text(g, time, 24, 9, c, 0.95f, false);
        Gfx.rrect(g, W / 2 - 32, 8, 64, 17, 8, 0xFF000000);       // dynamic island
        Gfx.circle(g, W / 2 + 21, 16, 3, 0xFF14142A);

        int bars = 4;
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null && Minecraft.getInstance().player != null) {
            PlayerInfo me = conn.getPlayerInfo(Minecraft.getInstance().player.getUUID());
            int ping = me == null ? 0 : me.getLatency();
            bars = ping <= 0 || ping < 60 ? 4 : ping < 120 ? 3 : ping < 250 ? 2 : 1;
        }
        for (int i = 0; i < 4; i++) {
            int h = 3 + i * 2;
            g.fill(W - 94 + i * 4, 21 - h, W - 91 + i * 4, 21, i < bars ? c : Gfx.alpha(c, 90));
        }
        int pct = Math.round(cfg.battery);
        Gfx.textR(g, pct + "%", W - 50, 10, c, 0.7f);
        Gfx.rrect(g, W - 46, 10, 22, 11, 4, Gfx.alpha(c, 110));
        int fill = Math.max(2, Math.round(18 * cfg.battery / 100f));
        int fc = cfg.battery <= 20 ? 0xFFFF453A : c;
        Gfx.rrect(g, W - 44, 12, fill, 7, 2, fc);
        g.fill(W - 23, 13, W - 21, 18, Gfx.alpha(c, 110));
    }

    // ---- home screen -------------------------------------------------------------------------------------------

    private void drawHome(GuiGraphics g, int mx, int my) {
        PhoneConfig cfg = PhoneConfig.get();
        String t = LocalTime.now().format(DateTimeFormatter.ofPattern(cfg.use24h ? "HH:mm" : "h:mm"));
        Gfx.textC(g, t, W / 2f, 46, 0xFFFFFFFF, 3.4f, true);
        Gfx.textC(g, LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), W / 2f, 80, 0xDDFFFFFF, 0.9f, true);

        home.clear();
        List<AppInfo> grid = new ArrayList<>();
        grid.add(Apps.get("library"));
        grid.add(Apps.get("store"));
        for (AppInfo a : Apps.ALL) if (!a.core() && Apps.installed(a)) grid.add(a);
        for (int i = 0; i < grid.size() && i < 12; i++)
            home.add(new HomeEntry(grid.get(i), 12 + (i % 4) * 46, 118 + (i / 4) * 62));

        Gfx.rrect(g, 8, 338, W - 16, 62, 18, 0x55FFFFFF);          // dock
        for (int i = 0; i < DOCK.length; i++) home.add(new HomeEntry(Apps.get(DOCK[i]), 12 + i * 46, 350));

        for (HomeEntry h : home) {
            boolean hover = Gfx.in(mx, my, h.x, h.y, 38, 38);
            if (hover) Gfx.rrect(g, h.x - 2, h.y - 2, 42, 42, 12, 0x44FFFFFF);
            Icons.draw(g, h.info.id(), h.x, h.y, 38);
            boolean inDock = h.y >= 338;
            if (!inDock) Gfx.textC(g, h.info.name(), h.x + 19, h.y + 41, 0xFFFFFFFF, 0.65f, true);
        }
        // page dots
        Gfx.circle(g, W / 2, 326, 2, 0xFFFFFFFF);
    }

    // ---- input -------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent ev, boolean dbl) {
        if (open < 0.9f) return true;
        int x = lx(ev.x()), y = ly(ev.y()), b = ev.button();
        if (x < -8 || x > W + 8 || y < -8 || y > H + 8) {
            onClose();
            return true;
        }
        if (CallState.phase == CallState.Phase.INCOMING && !(isFaceTime() && !closingApp) && Gfx.in(x, y, 10, 30, W - 20, 34)) {
            launchId("facetime");
            return true;
        }
        if (app != null) {
            if (closingApp || appAnim < 1f) return true;
            if (y >= H - 22) {
                goHome();
                click();
                return true;
            }
            app.click(x, y, b);
            return true;
        }
        if (Gfx.in(x, y, 20, 40, W - 40, 52)) {                      // clock widget: change wallpaper
            PhoneConfig cfg = PhoneConfig.get();
            cfg.wallpaper = (cfg.wallpaper + 1) % WALLPAPERS.length;
            click();
            return true;
        }
        for (HomeEntry h : home) {
            if (Gfx.in(x, y, h.x - 2, h.y - 2, 42, 42)) {
                launch(h.info, h.x + 19, h.y + 19);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent ev) {
        if (app != null && appAnim >= 1f && !closingApp) app.release(lx(ev.x()), ly(ev.y()));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
        if (app != null && appAnim >= 1f && !closingApp) app.drag(lx(ev.x()), ly(ev.y()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (app != null && appAnim >= 1f && !closingApp) app.scroll((float) sy);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent ev) {
        int key = ev.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (app != null && !closingApp) {
                if (!app.back()) goHome();
            } else onClose();
            return true;
        }
        boolean typing = app != null && app.wantsText();
        if (!typing && StrengthPhoneClient.OPEN_KEY != null
                && KeyBindingHelper.getBoundKeyOf(StrengthPhoneClient.OPEN_KEY).getValue() == key) {
            onClose();
            return true;
        }
        if (app != null && appAnim >= 1f && !closingApp) app.key(key, true);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent ev) {
        if (app != null && appAnim >= 1f && !closingApp) app.key(ev.key(), false);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent ev) {
        if (app != null && app.wantsText() && appAnim >= 1f) app.typed((char) ev.codepoint());
        return true;
    }

    @Override
    public void removed() {
        if (app != null) app.onClose();
        PhoneConfig.save();
    }
}
