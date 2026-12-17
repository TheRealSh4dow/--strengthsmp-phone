package dev.strengthphone.client.ui;

import dev.strengthphone.client.CallState;
import dev.strengthphone.client.Notifications;
import dev.strengthphone.client.PhoneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * The phone itself: lock screen, home screen (icons, folder, search pill, dock), app switching, notification center,
 * search, nav buttons, status bar. A singleton shared by the full-screen {@link PhoneScreen}, the held HUD phone and
 * the offhand cursor screen. All coordinates are phone-logical (0..W, 0..H); the caller sets the pose transform.
 */
public final class PhoneUI {
    public static final PhoneUI I = new PhoneUI();
    public static final int W = App.W, H = App.H;
    private static final String[] DOCK = {"contacts", "facetime", "camera", "clock"};
    private static final int ACCENT = 0xFF8B3DFF;

    private record Item(AppInfo info, int x, int y, boolean folder) {}
    private record Hit(int x, int y, int w, int h, Object payload) {
        boolean in(int mx, int my) { return Gfx.in(mx, my, x, y, w, h); }
    }

    private enum Ov { NONE, NOTIF, SEARCH, FOLDER, SWITCHER }

    private final List<Item> home = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();           // hit boxes of the current overlay
    private final LinkedHashMap<String, App> running = new LinkedHashMap<>();
    private final TextField search = new TextField();
    private Ov ov = Ov.NONE;
    private App app;
    private String appId = "";
    private float appAnim, notifAnim, lockOff, notifScroll;
    private boolean closingApp, locked = true, unlocking;
    private float icx = W / 2f, icy = H / 2f;
    private long last = System.nanoTime(), lastDrawMs, lastHomeTap;
    private int swIndex;
    public boolean closeRequested;

    private PhoneUI() {
        search.max = 20;
    }

    // ---- state queries -----------------------------------------------------------------------------------------

    public App app() { return app; }
    public boolean atHome() { return app == null; }
    public boolean ready() { return app != null && !closingApp && appAnim >= 1f && ov == Ov.NONE && !locked; }
    public boolean typing() { return !locked && (ov == Ov.SEARCH || (app != null && ov == Ov.NONE && app.wantsText())); }
    public boolean usesKeys() { return ready() && app.usesKeys(); }
    public boolean isLocked() { return locked; }

    // ---- app control -------------------------------------------------------------------------------------------

    public void launch(AppInfo info, int x, int y) {
        if (info == null) return;
        ov = Ov.NONE;
        search.focused = false;
        App inst = running.remove(info.id());
        if (inst == null) inst = info.create(this);
        running.put(info.id(), inst);               // most recently used goes last
        app = inst;
        appId = info.id();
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

    /** Home button / Return-to-home key: closes overlays and the current app. */
    public void home() {
        ov = Ov.NONE;
        search.focused = false;
        goHome();
    }

    public void toggleNotifications() {
        if (locked) return;
        ov = ov == Ov.NOTIF ? Ov.NONE : Ov.NOTIF;
        notifScroll = 0;
        click();
    }

    public void toggleSwitcher() {
        if (locked) return;
        ov = ov == Ov.SWITCHER ? Ov.NONE : Ov.SWITCHER;
        swIndex = 0;
        click();
    }

    public void lockNow() {
        locked = true;
        unlocking = false;
        lockOff = 0;
        ov = Ov.NONE;
    }

    private void unlock() {
        if (!unlocking) unlocking = true;
        click();
    }

    /** Instantly drops the current app from memory if it must not stay open (camera). */
    public void closeNow() {
        if (app != null && !app.keepAlive()) {
            app.onClose();
            running.remove(appId);
            app = null;
            closingApp = false;
            appAnim = 0;
        }
    }

    /** ESC / back behaviour. Returns true if the phone consumed it (false = nothing left to go back from). */
    public boolean back() {
        if (locked) return false;
        if (ov != Ov.NONE) {
            ov = Ov.NONE;
            search.focused = false;
            return true;
        }
        if (app == null || closingApp) return false;
        if (!app.back()) goHome();
        return true;
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4f));
    }

    public static PlayerInfo peerInfo() {
        var conn = Minecraft.getInstance().getConnection();
        return conn != null && CallState.peerId != null ? conn.getPlayerInfo(CallState.peerId) : null;
    }

    private static float ease(float t) {
        float u = 1 - Math.max(0, Math.min(1, t));
        return 1 - u * u * u;
    }

    private boolean isFaceTime() {
        return app instanceof dev.strengthphone.client.app.FaceTimeApp;
    }

    // ---- drawing -----------------------------------------------------------------------------------------------

    public void draw(GuiGraphics g, int mx, int my, boolean interactive) {
        long nowN = System.nanoTime();
        float dt = Math.min(0.05f, (nowN - last) / 1e9f);
        last = nowN;
        long nowMs = System.currentTimeMillis();
        PhoneConfig cfg = PhoneConfig.get();
        if (lastDrawMs == 0) locked = cfg.lockSeconds > 0;
        else if (nowMs - lastDrawMs > 800) {                           // phone was hidden for a while
            ov = Ov.NONE;
            if (cfg.lockSeconds > 0 && nowMs - lastDrawMs > cfg.lockSeconds * 1000L) lockNow();
        }
        lastDrawMs = nowMs;

        if (app != null && !locked) {
            if (closingApp) {
                appAnim -= dt * 5f;
                if (appAnim <= 0) {
                    if (!app.keepAlive()) {
                        app.onClose();
                        running.remove(appId);
                    }
                    app = null;
                    closingApp = false;
                    appAnim = 0;
                }
            } else appAnim = Math.min(1f, appAnim + dt * 5f);
        }
        if (unlocking) {
            lockOff += dt * 3.2f;
            if (lockOff >= 1f) { locked = false; unlocking = false; lockOff = 0; }
        }
        notifAnim = Math.max(0, Math.min(1, notifAnim + (ov == Ov.NOTIF ? 1 : -1) * dt * 6f));
        cfg.drain(dt);
        if (!interactive || locked) { mx = -999; my = -999; }

        // frame: rim + bezel + side buttons
        Gfx.rrect(g, -8, -8, W + 16, H + 16, 33, 0xFF3A3548);
        Gfx.rrect(g, -6, -6, W + 12, H + 12, 31, 0xFF000000);
        g.fill(-10, 70, -8, 92, 0xFF3A3548);
        g.fill(-10, 104, -8, 134, 0xFF3A3548);
        g.fill(-10, 142, -8, 172, 0xFF3A3548);
        g.fill(W + 8, 118, W + 10, 168, 0xFF3A3548);

        boolean appFull = app != null && !closingApp && appAnim >= 1f;
        if (!locked || unlocking) {
            if (!appFull) {
                Gfx.rrectGrad(g, 0, 0, W, H, 24, Wallpapers.top(), Wallpapers.bottom());
                drawHome(g, ov == Ov.NONE ? mx : -999, ov == Ov.NONE ? my : -999);
            }
            if (app != null) {
                float t = ease(appAnim);
                g.pose().pushMatrix();
                g.pose().translate(icx + (W / 2f - icx) * t, icy + (H / 2f - icy) * t);
                float sc = 0.15f + 0.85f * t;
                g.pose().scale(sc, sc);
                g.pose().translate(-W / 2f, -H / 2f);
                app.render(g, appFull && ov == Ov.NONE ? mx : -999, appFull && ov == Ov.NONE ? my : -999, dt);
                g.pose().popMatrix();
            }
            drawOverlays(g, mx, my);
            drawBanners(g);
        }
        boolean light = locked || ov != Ov.NONE || app == null || appAnim < 0.5f || app.lightStatus();
        if (locked || unlocking) {
            g.pose().pushMatrix();
            g.pose().translate(0, -ease(lockOff) * (H + 10));
            drawLock(g);
            g.pose().popMatrix();
        }
        statusBar(g, light);
        if (!locked || unlocking) nav(g, light || (app != null && app.transparent() && appAnim >= 1f), mx, my);
        else Gfx.rrect(g, W / 2 - 34, H - 11, 68, 4, 2, 0xFFFFFFFF);
        corners(g, 24, 0xFF000000);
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

    // ---- lock screen -------------------------------------------------------------------------------------------

    private void drawLock(GuiGraphics g) {
        PhoneConfig cfg = PhoneConfig.get();
        Gfx.rrectGrad(g, 0, 0, W, H, 24, Wallpapers.top(), Wallpapers.bottom());
        Gfx.rrect(g, W / 2 - 6, 40, 12, 9, 2, 0xCCFFFFFF);                     // padlock
        Gfx.line(g, W / 2 - 4, 40, W / 2 - 4, 35, 0xCCFFFFFF, 2);
        Gfx.line(g, W / 2 + 4, 40, W / 2 + 4, 35, 0xCCFFFFFF, 2);
        Gfx.line(g, W / 2 - 4, 35, W / 2 + 4, 35, 0xCCFFFFFF, 2);
        String t = LocalTime.now().format(DateTimeFormatter.ofPattern(cfg.use24h ? "HH:mm" : "h:mm"));
        Gfx.textC(g, t, W / 2f, 62, 0xFFFFFFFF, 4.4f, true);
        Gfx.textC(g, LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), W / 2f, 106, 0xDDFFFFFF, 0.95f, true);
        int y = 150;
        List<Notifications.Note> list = Notifications.LIST;
        for (int i = 0; i < Math.min(3, list.size()); i++) {
            Notifications.Note n = list.get(i);
            Gfx.rrect(g, 12, y, W - 24, 38, 12, 0x66000000);
            Icons.drawStyled(g, n.appId, 18, y + 7, 24);
            Gfx.text(g, n.title, 48, y + 8, 0xFFFFFFFF, 0.8f, false);
            Gfx.text(g, clip(n.text, W - 70, 0.7f), 48, y + 20, 0xFFC8C0DC, 0.7f, false);
            Gfx.textR(g, Notifications.ago(n.time), W - 18, y + 8, 0xFF9A90B8, 0.6f);
            y += 42;
        }
        if (list.isEmpty()) Gfx.textC(g, "No notifications", W / 2f, 160, 0x99FFFFFF, 0.8f, false);
        int a = 120 + (int) (100 * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 400.0)));
        Gfx.textC(g, "Click or press Enter to unlock", W / 2f, H - 52, (a << 24) | 0xFFFFFF, 0.85f, false);
    }

    private static String clip(String s, float maxW, float scale) {
        while (s.length() > 1 && Gfx.textW(s, scale) > maxW) s = s.substring(0, s.length() - 1);
        return s;
    }

    // ---- home screen -------------------------------------------------------------------------------------------

    private List<AppInfo> installedGames() {
        List<AppInfo> l = new ArrayList<>();
        for (AppInfo a : Apps.ALL) if (!a.core() && a.category().equals("Games") && Apps.installed(a)) l.add(a);
        return l;
    }

    private void drawHome(GuiGraphics g, int mx, int my) {
        PhoneConfig cfg = PhoneConfig.get();
        String t = LocalTime.now().format(DateTimeFormatter.ofPattern(cfg.use24h ? "HH:mm" : "h:mm"));
        Gfx.textC(g, t, W / 2f, 44, 0xFFFFFFFF, 3.4f, true);
        Gfx.textC(g, LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), W / 2f, 78, 0xDDFFFFFF, 0.9f, true);

        home.clear();
        List<Item> items = new ArrayList<>();
        items.add(new Item(Apps.get("library"), 0, 0, false));
        items.add(new Item(Apps.get("store"), 0, 0, false));
        items.add(new Item(Apps.get("settings"), 0, 0, false));
        for (String id : new String[]{"calculator", "notes", "maps", "piano"}) items.add(new Item(Apps.get(id), 0, 0, false));
        List<AppInfo> games = installedGames();
        if (games.size() >= 2) items.add(new Item(null, 0, 0, true));
        else for (AppInfo a : games) items.add(new Item(a, 0, 0, false));
        for (int i = 0; i < items.size() && i < 12; i++) {
            Item it = items.get(i);
            home.add(new Item(it.info, 12 + (i % 4) * 46, 108 + (i / 4) * 60, it.folder));
        }

        Gfx.rrect(g, 8, 338, W - 16, 62, 18, 0x66160B26);          // dock
        Gfx.rrect(g, 8, 338, W - 16, 1, 0, 0x33FFFFFF);
        for (int i = 0; i < DOCK.length; i++) home.add(new Item(Apps.get(DOCK[i]), 12 + i * 46, 350, false));

        for (Item h : home) {
            boolean hv = Gfx.in(mx, my, h.x, h.y, 38, 38);
            if (hv) Gfx.rrect(g, h.x - 2, h.y - 2, 42, 42, 12, 0x44FFFFFF);
            if (h.folder) {
                Gfx.rrect(g, h.x, h.y, 38, 38, 10, 0x77FFFFFF);
                for (int i = 0; i < Math.min(4, games.size()); i++)
                    Icons.drawStyled(g, games.get(i).id(), h.x + 3 + (i % 2) * 18, h.y + 3 + (i / 2) * 18, 16);
                Gfx.textC(g, "Games", h.x + 19, h.y + 41, 0xFFFFFFFF, 0.65f, true);
            } else {
                Icons.drawStyled(g, h.info.id(), h.x, h.y, 38);
                if (h.y < 338) Gfx.textC(g, h.info.name(), h.x + 19, h.y + 41, 0xFFFFFFFF, 0.65f, true);
            }
        }
        // search pill
        boolean sh = Gfx.in(mx, my, 56, 316, 88, 15);
        Gfx.rrect(g, 56, 316, 88, 15, 7, sh ? 0x66FFFFFF : 0x44FFFFFF);
        Gfx.textC(g, "Search", W / 2f, 320, 0xFFFFFFFF, 0.75f, false);
    }

    // ---- overlays ------------------------------------------------------------------------------------------------

    private void drawOverlays(GuiGraphics g, int mx, int my) {
        hits.clear();
        switch (ov) {
            case FOLDER -> drawFolder(g, mx, my);
            case SEARCH -> drawSearch(g, mx, my);
            case SWITCHER -> drawSwitcher(g, mx, my);
            default -> { }
        }
        if (notifAnim > 0.01f) drawNotif(g, mx, my);
    }

    private void drawFolder(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0x99000000);
        List<AppInfo> games = installedGames();
        int rows = (games.size() + 2) / 3, ph = 40 + rows * 60;
        Gfx.rrect(g, 16, 110, W - 32, ph, 20, 0xE6241440);
        Gfx.textC(g, "Games", W / 2f, 120, 0xFFFFFFFF, 1.0f, false);
        for (int i = 0; i < games.size(); i++) {
            int x = 32 + (i % 3) * 52, y = 142 + (i / 3) * 60;
            if (Gfx.in(mx, my, x - 3, y - 3, 44, 56)) Gfx.rrect(g, x - 3, y - 3, 44, 56, 12, 0x33FFFFFF);
            Icons.drawStyled(g, games.get(i).id(), x, y, 38);
            Gfx.textC(g, games.get(i).name(), x + 19, y + 41, 0xFFFFFFFF, 0.6f, false);
            hits.add(new Hit(x - 3, y - 3, 44, 56, games.get(i)));
        }
        hits.add(new Hit(16, 110, W - 32, ph, "panel"));
    }

    private List<AppInfo> searchResults() {
        List<AppInfo> out = new ArrayList<>();
        String f = search.text.toLowerCase();
        for (AppInfo a : Apps.ALL)
            if (Apps.installed(a) && (f.isEmpty() || a.name().toLowerCase().contains(f))) out.add(a);
        return out;
    }

    private void drawSearch(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0xF00B0614);
        search.draw(g, 12, 38, W - 24, 22, "Search apps", 0xFF2A1A44, 0xFFFFFFFF, 0xFF9A90B8);
        Gfx.text(g, search.text.isEmpty() ? "SUGGESTIONS" : "APPS", 16, 70, 0xFF9A90B8, 0.65f, false);
        List<AppInfo> res = searchResults();
        for (int i = 0; i < res.size() && i < 8; i++) {
            int y = 82 + i * 38;
            boolean hv = Gfx.in(mx, my, 12, y, W - 24, 34);
            Gfx.rrect(g, 12, y, W - 24, 34, 12, hv ? 0x55FFFFFF : 0x33FFFFFF);
            Icons.drawStyled(g, res.get(i).id(), 18, y + 4, 26);
            Gfx.text(g, res.get(i).name(), 52, y + 8, 0xFFFFFFFF, 0.9f, false);
            Gfx.text(g, res.get(i).category(), 52, y + 20, 0xFF9A90B8, 0.65f, false);
            hits.add(new Hit(12, y, W - 24, 34, res.get(i)));
        }
        if (res.isEmpty()) Gfx.textC(g, "No results", W / 2f, 100, 0xFF9A90B8, 0.9f, false);
    }

    private void drawSwitcher(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0xF00B0614);
        Gfx.textC(g, "Recent apps", W / 2f, 36, 0xFFFFFFFF, 1.0f, false);
        List<Map.Entry<String, App>> cards = new ArrayList<>(running.entrySet());
        Collections.reverse(cards);
        if (cards.isEmpty()) {
            Gfx.textC(g, "No apps open", W / 2f, 200, 0xFF9A90B8, 0.9f, false);
            return;
        }
        swIndex = Math.max(0, Math.min(cards.size() - 1, swIndex));
        Map.Entry<String, App> e = cards.get(swIndex);
        AppInfo info = Apps.get(e.getKey());
        int cw = 116, chh = 244, x = (W - cw) / 2, y = 64;
        Gfx.rrect(g, x - 3, y - 3, cw + 6, chh + 6, 14, 0xFF8B3DFF);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(cw / (float) W, chh / (float) H);
        e.getValue().render(g, -999, -999, 0f);
        g.pose().popMatrix();
        Gfx.textC(g, info == null ? e.getKey() : info.name(), W / 2f, y + chh + 8, 0xFFFFFFFF, 0.9f, false);
        Gfx.textC(g, "Tap to open  -  x to close", W / 2f, y + chh + 22, 0xFF9A90B8, 0.65f, false);
        Gfx.circle(g, x + cw - 6, y + 6, 8, 0xFFFF3B30);
        Gfx.line(g, x + cw - 9, y + 3, x + cw - 3, y + 9, 0xFFFFFFFF, 2);
        Gfx.line(g, x + cw - 9, y + 9, x + cw - 3, y + 3, 0xFFFFFFFF, 2);
        hits.add(new Hit(x + cw - 14, y - 2, 16, 16, "close:" + e.getKey()));
        hits.add(new Hit(x, y, cw, chh, "open:" + e.getKey()));
        if (swIndex > 0) { Gfx.text(g, "<", 10, 180, 0xFFFFFFFF, 2f, false); hits.add(new Hit(4, 160, 28, 50, "prev")); }
        if (swIndex < cards.size() - 1) { Gfx.text(g, ">", W - 20, 180, 0xFFFFFFFF, 2f, false); hits.add(new Hit(W - 32, 160, 28, 50, "next")); }
        Gfx.textC(g, (swIndex + 1) + " / " + cards.size(), W / 2f, y + chh + 36, 0xFF6F6590, 0.65f, false);
    }

    private void drawNotif(GuiGraphics g, int mx, int my) {
        float e = ease(notifAnim);
        int ph = (int) (300 * e);
        g.fill(0, 0, W, H, ((int) (110 * e)) << 24);
        Gfx.rrect(g, 8, 26, W - 16, Math.max(2, ph), 18, 0xF0160B26);
        if (ph < 120) return;
        Gfx.text(g, "Notifications", 18, 36, 0xFFFFFFFF, 1.0f, false);
        boolean ch = Gfx.in(mx, my, W - 62, 34, 44, 14);
        Gfx.button(g, W - 62, 34, 44, 14, "Clear", 0xFF3A2466, 0xFFFFFFFF, ch);
        hits.add(new Hit(W - 62, 34, 44, 14, "clear"));
        List<Notifications.Note> list = Notifications.LIST;
        int rowH = 42, top = 56, avail = ph - 40;
        notifScroll = Math.max(0, Math.min(notifScroll, Math.max(0, list.size() * rowH - avail)));
        for (int i = 0; i < list.size(); i++) {
            int y = top + i * rowH - (int) notifScroll;
            if (y < top - 2 || y + 38 > 26 + ph - 6) continue;
            Notifications.Note n = list.get(i);
            boolean hv = Gfx.in(mx, my, 14, y, W - 28, 38);
            Gfx.rrect(g, 14, y, W - 28, 38, 12, hv ? 0x66FFFFFF : 0x33FFFFFF);
            Icons.drawStyled(g, n.appId, 20, y + 7, 24);
            Gfx.text(g, n.title, 50, y + 8, 0xFFFFFFFF, 0.8f, false);
            Gfx.text(g, clip(n.text, W - 76, 0.7f), 50, y + 20, 0xFFC8C0DC, 0.7f, false);
            Gfx.textR(g, Notifications.ago(n.time), W - 20, y + 8, 0xFF9A90B8, 0.6f);
            hits.add(new Hit(14, y, W - 28, 38, n));
        }
        if (list.isEmpty()) Gfx.textC(g, "No notifications", W / 2f, 120, 0xFF9A90B8, 0.9f, false);
        hits.add(new Hit(8, 26, W - 16, ph, "panel"));
    }

    // ---- banners (incoming call / new notification) ----------------------------------------------------------

    private boolean callBannerVisible() {
        return CallState.phase == CallState.Phase.INCOMING && !(app != null && appAnim > 0.9f && isFaceTime());
    }

    private boolean toastVisible() {
        return !callBannerVisible() && Notifications.toastActive() && ov == Ov.NONE;
    }

    private void drawBanners(GuiGraphics g) {
        if (callBannerVisible()) {
            Gfx.rrect(g, 10, 30, W - 20, 34, 12, 0xF01E1033);
            Gfx.avatar(g, CallState.peerName, peerInfo(), 16, 35, 24);
            Gfx.text(g, CallState.peerName, 46, 37, 0xFFFFFFFF, 0.9f, false);
            Gfx.text(g, "FaceTime - tap to answer", 46, 49, 0xFF8EE08E, 0.75f, false);
        } else if (toastVisible()) {
            Notifications.Note n = Notifications.toast;
            Gfx.rrect(g, 10, 30, W - 20, 34, 12, 0xF01E1033);
            Icons.drawStyled(g, n.appId, 16, 35, 24);
            Gfx.text(g, n.title, 46, 37, 0xFFFFFFFF, 0.85f, false);
            Gfx.text(g, clip(n.text, W - 66, 0.7f), 46, 49, 0xFFC8C0DC, 0.7f, false);
        }
    }

    // ---- status bar + nav ----------------------------------------------------------------------------------------

    private void statusBar(GuiGraphics g, boolean light) {
        PhoneConfig cfg = PhoneConfig.get();
        int c = light ? 0xFFFFFFFF : 0xFF000000;
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern(cfg.use24h ? "HH:mm" : "h:mm"));
        Gfx.text(g, time, 24, 9, c, 0.95f, false);
        Gfx.rrect(g, W / 2 - 32, 8, 64, 17, 8, 0xFF000000);       // dynamic island
        Gfx.circle(g, W / 2 + 21, 16, 3, 0xFF2A1458);
        if (!Notifications.LIST.isEmpty()) Gfx.circle(g, W / 2 - 24, 16, 2, 0xFF8B3DFF);   // unread dot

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
        Gfx.textR(g, Math.round(cfg.battery) + "%", W - 50, 10, c, 0.7f);
        Gfx.rrect(g, W - 46, 10, 22, 11, 4, Gfx.alpha(c, 110));
        int fill = Math.max(2, Math.round(18 * cfg.battery / 100f));
        Gfx.rrect(g, W - 44, 12, fill, 7, 2, cfg.battery <= 20 ? 0xFFFF453A : c);
        g.fill(W - 23, 13, W - 21, 18, Gfx.alpha(c, 110));
    }

    private void nav(GuiGraphics g, boolean light, int mx, int my) {
        int c = light ? 0xFFFFFFFF : 0xFF000000;
        Gfx.rrect(g, W / 2 - 34, H - 11, 68, 4, 2, c);
        int ba = Gfx.in(mx, my, 0, H - 24, 64, 24) ? 255 : 170;
        int bc = Gfx.alpha(c, ba);
        Gfx.line(g, 30, H - 17, 24, H - 12, bc, 2);                 // back chevron
        Gfx.line(g, 24, H - 12, 30, H - 7, bc, 2);
        int sa = Gfx.in(mx, my, W - 64, H - 24, 64, 24) ? 255 : 170;                      // app switcher
        Gfx.rrect(g, W - 31, H - 16, 11, 11, 3, Gfx.alpha(c, sa));
        Gfx.rrect(g, W - 29, H - 14, 7, 7, 2, light ? 0xFF241440 : 0xFFE0E0E8);
    }

    // ---- input (logical coordinates) -----------------------------------------------------------------------------

    public boolean click(int x, int y, int b) {
        if (x < -8 || x > W + 8 || y < -8 || y > H + 8) {
            closeRequested = true;
            return true;
        }
        if (locked) {
            unlock();
            return true;
        }
        if (unlocking) return true;

        if (y >= H - 24) {                                           // navigation bar
            long now = System.currentTimeMillis();
            if (x < 64) {
                if (!back()) { /* already home */ }
            } else if (x > W - 64) toggleSwitcher();
            else {
                boolean dbl = now - lastHomeTap < 380;
                lastHomeTap = now;
                if (dbl) toggleSwitcher();
                else home();
            }
            click();
            return true;
        }
        if (y < 26) {                                                // status bar: pull down notifications
            toggleNotifications();
            return true;
        }
        if (ov != Ov.NONE) return clickOverlay(x, y);
        if (callBannerVisible() && Gfx.in(x, y, 10, 30, W - 20, 34)) {
            launchId("facetime");
            return true;
        }
        if (toastVisible() && Gfx.in(x, y, 10, 30, W - 20, 34)) {
            String id = Notifications.toast.appId;
            Notifications.toastAt = 0;
            if (Apps.get(id) != null) launchId(id);
            return true;
        }
        if (app != null) {
            if (closingApp || appAnim < 1f) return true;
            app.click(x, y, b);
            return true;
        }
        // home screen
        if (Gfx.in(x, y, 56, 316, 88, 15)) {
            ov = Ov.SEARCH;
            search.text = "";
            search.focused = true;
            click();
            return true;
        }
        for (Item h : home) {
            if (Gfx.in(x, y, h.x - 2, h.y - 2, 42, 42)) {
                if (h.folder) { ov = Ov.FOLDER; click(); }
                else launch(h.info, h.x + 19, h.y + 19);
                return true;
            }
        }
        if (Gfx.in(x, y, 20, 36, W - 40, 52)) {                      // clock widget: next wallpaper
            PhoneConfig cfg = PhoneConfig.get();
            cfg.wallpaper = (Math.max(0, cfg.wallpaper) + 1) % Wallpapers.NAMES.length;
            click();
        }
        return true;
    }

    private boolean clickOverlay(int x, int y) {
        Hit hit = null;
        for (Hit h : hits) if (h.in(x, y)) { hit = h; break; }     // first match wins (items are added before panels)
        switch (ov) {
            case FOLDER -> {
                if (hit != null && hit.payload instanceof AppInfo a) launch(a, x, y);
                else if (hit == null) ov = Ov.NONE;
            }
            case SEARCH -> {
                search.focused = Gfx.in(x, y, 12, 38, W - 24, 22);
                if (hit != null && hit.payload instanceof AppInfo a) launch(a, x, y);
            }
            case SWITCHER -> {
                if (hit == null) { ov = Ov.NONE; break; }
                String p = (String) hit.payload;
                if (p.startsWith("open:")) launch(Apps.get(p.substring(5)), W / 2, H / 2);
                else if (p.startsWith("close:")) {
                    String id = p.substring(6);
                    App a = running.remove(id);
                    if (a != null) a.onClose();
                    if (app == a) { app = null; closingApp = false; appAnim = 0; }
                    click();
                } else if (p.equals("prev")) swIndex--;
                else if (p.equals("next")) swIndex++;
            }
            case NOTIF -> {
                if (hit == null) { ov = Ov.NONE; break; }
                if ("clear".equals(hit.payload)) { Notifications.LIST.clear(); click(); }
                else if (hit.payload instanceof Notifications.Note n) {
                    Notifications.LIST.remove(n);
                    if (Apps.get(n.appId) != null) launchId(n.appId);
                    ov = Ov.NONE;
                }
            }
            default -> { }
        }
        return true;
    }

    public void release(int x, int y) { if (ready()) app.release(x, y); }
    public void drag(int x, int y) { if (ready()) app.drag(x, y); }

    public void scroll(float a) {
        if (locked) return;
        if (ov == Ov.NOTIF) notifScroll -= a * 24;
        else if (ov == Ov.SWITCHER) swIndex -= (int) Math.signum(a);
        else if (ready()) app.scroll(a);
    }

    public void key(int key, boolean down) {
        if (locked) {
            if (down && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE)) unlock();
            return;
        }
        if (ov == Ov.SEARCH) {
            if (down) {
                search.key(key);
                if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
                    List<AppInfo> r = searchResults();
                    if (!r.isEmpty()) launch(r.get(0), W / 2, H / 2);
                }
            }
            return;
        }
        if (ready()) app.key(key, down);
    }

    public void typed(char c) {
        if (locked) return;
        if (ov == Ov.SEARCH) search.type(c);
        else if (ready() && app.wantsText()) app.typed(c);
    }
}
