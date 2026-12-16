package dev.strengthphone.client.app;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;

/** Settings: wallpapers, icon style, lock screen, clock format, notifications, held-phone options, messaging. */
public class SettingsApp extends App {
    private static final int BG = 0xFF120A20, CARD = 0xFF241440, ACC = 0xFF8B3DFF, DIM = 0xFF9A90B8;
    private static final int TOP = 40, BOTTOM = H - 24;
    private final TextField fTop = new TextField(), fBottom = new TextField(), fItem = new TextField(), fCmd = new TextField();
    private float scroll;
    private String status = "";

    public SettingsApp(PhoneUI p) {
        super(p);
        PhoneConfig c = PhoneConfig.get();
        fTop.text = c.customTop;
        fBottom.text = c.customBottom;
        fItem.text = c.offhandItem;
        fCmd.text = c.messageCommand;
        fTop.max = fBottom.max = 7;
        fItem.max = 40;
        fCmd.max = 24;
    }

    @Override public boolean lightStatus() { return true; }
    @Override public boolean wantsText() { return fTop.focused || fBottom.focused || fItem.focused || fCmd.focused; }

    private void header(GuiGraphics g, String s, int y) {
        Gfx.text(g, s.toUpperCase(), 16, y, DIM, 0.65f, false);
    }

    private void chip(GuiGraphics g, int x, int y, int w, String s, boolean on, int mx, int my) {
        boolean hv = Gfx.in(mx, my, x, y, w, 16);
        Gfx.button(g, x, y, w, 16, s, on ? ACC : (hv ? 0xFF3A2466 : CARD), 0xFFFFFFFF, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        PhoneConfig c = PhoneConfig.get();
        g.fill(0, 0, W, H, BG);
        int y0 = TOP + 6 - (int) scroll;

        header(g, "Wallpaper", y0);
        for (int i = 0; i < Wallpapers.NAMES.length; i++) {
            int x = 12 + (i % 4) * 45, y = y0 + 12 + (i / 4) * 48;
            Gfx.rrectGrad(g, x, y, 40, 42, 8, Wallpapers.COLORS[i][0], Wallpapers.COLORS[i][1]);
            if (c.wallpaper == i) Gfx.rrect(g, x + 14, y + 32, 12, 4, 2, 0xFFFFFFFF);
            Gfx.textC(g, Wallpapers.NAMES[i].split(" ")[0], x + 20, y + 14, 0xFFFFFFFF, 0.55f, true);
        }
        Gfx.text(g, "Custom gradient (hex)", 16, y0 + 112, 0xFFFFFFFF, 0.75f, false);
        fTop.draw(g, 12, y0 + 124, 84, 16, "#top", CARD, 0xFFFFFFFF, DIM);
        fBottom.draw(g, 104, y0 + 124, 84, 16, "#bottom", CARD, 0xFFFFFFFF, DIM);
        Gfx.button(g, 12, y0 + 144, 176, 16, c.wallpaper < 0 ? "Custom wallpaper active - apply" : "Apply custom wallpaper",
                c.wallpaper < 0 ? ACC : CARD, 0xFFFFFFFF, Gfx.in(mx, my, 12, y0 + 144, 176, 16));

        header(g, "App icon style", y0 + 172);
        String[] st = {"Default", "Shadow", "Glass"};
        for (int i = 0; i < 3; i++) chip(g, 12 + i * 60, y0 + 186, 56, st[i], c.iconStyle == i, mx, my);
        for (int i = 0; i < 3; i++) {
            Icons.draw(g, "facetime", 20 + i * 60, y0 + 206, 24);
            int save = c.iconStyle;
            c.iconStyle = i;
            Icons.drawStyled(g, "facetime", 20 + i * 60, y0 + 206, 24);
            c.iconStyle = save;
        }

        header(g, "Lock screen", y0 + 240);
        String[] lk = {"Off", "30 s", "2 min", "10 min"};
        int[] lv = {0, 30, 120, 600};
        for (int i = 0; i < 4; i++) chip(g, 12 + i * 45, y0 + 254, 41, lk[i], c.lockSeconds == lv[i], mx, my);
        Gfx.button(g, 12, y0 + 276, 176, 16, "Lock now", CARD, 0xFFFFFFFF, Gfx.in(mx, my, 12, y0 + 276, 176, 16));

        header(g, "Clock", y0 + 304);
        chip(g, 12, y0 + 318, 176, c.use24h ? "24-hour time (tap for 12-hour)" : "12-hour time (tap for 24-hour)", false, mx, my);

        header(g, "Notifications", y0 + 346);
        chip(g, 12, y0 + 360, 176, c.notifyMentions ? "Chat mentions and whispers: ON" : "Chat mentions and whispers: OFF", c.notifyMentions, mx, my);

        header(g, "Held phone", y0 + 388);
        String[] sz = {"Small", "Medium", "Large"};
        for (int i = 0; i < 3; i++) chip(g, 12 + i * 60, y0 + 402, 56, sz[i], c.heldSize == i, mx, my);
        Gfx.text(g, "Require item in offhand (blank = off)", 16, y0 + 424, 0xFFFFFFFF, 0.7f, false);
        fItem.draw(g, 12, y0 + 436, 176, 16, "minecraft:clock", CARD, 0xFFFFFFFF, DIM);

        header(g, "Messaging", y0 + 466);
        fCmd.draw(g, 12, y0 + 480, 176, 16, "msg", CARD, 0xFFFFFFFF, DIM);
        chip(g, 12, y0 + 500, 176, c.chatPingFallback ? "FaceTime chat ping fallback: ON" : "FaceTime chat ping fallback: OFF", c.chatPingFallback, mx, my);

        Gfx.textC(g, "Strength SMP Phone 3.0", W / 2f, y0 + 530, DIM, 0.75f, false);
        Gfx.textC(g, "by TheRealSh4dow", W / 2f, y0 + 541, DIM, 0.7f, false);

        // header and footer drawn last (painter's algorithm)
        g.fill(0, 0, W, TOP, BG);
        g.fill(0, BOTTOM, W, H, BG);
        Gfx.text(g, "Settings", 14, 28, 0xFFFFFFFF, 1.5f, false);
        if (!status.isEmpty()) Gfx.textR(g, status, W - 14, 32, 0xFF8EE08E, 0.65f);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        PhoneConfig c = PhoneConfig.get();
        fTop.focused = fBottom.focused = fItem.focused = fCmd.focused = false;
        if (my < TOP || my >= BOTTOM) return true;
        int y0 = TOP + 6 - (int) scroll;
        status = "";
        for (int i = 0; i < Wallpapers.NAMES.length; i++) {
            int x = 12 + (i % 4) * 45, y = y0 + 12 + (i / 4) * 48;
            if (Gfx.in(mx, my, x, y, 40, 42)) c.wallpaper = i;
        }
        fTop.focused = Gfx.in(mx, my, 12, y0 + 124, 84, 16);
        fBottom.focused = Gfx.in(mx, my, 104, y0 + 124, 84, 16);
        if (Gfx.in(mx, my, 12, y0 + 144, 176, 16)) applyCustom();
        for (int i = 0; i < 3; i++) if (Gfx.in(mx, my, 12 + i * 60, y0 + 186, 56, 16)) c.iconStyle = i;
        int[] lv = {0, 30, 120, 600};
        for (int i = 0; i < 4; i++) if (Gfx.in(mx, my, 12 + i * 45, y0 + 254, 41, 16)) c.lockSeconds = lv[i];
        if (Gfx.in(mx, my, 12, y0 + 276, 176, 16)) phone.lockNow();
        if (Gfx.in(mx, my, 12, y0 + 318, 176, 16)) c.use24h = !c.use24h;
        if (Gfx.in(mx, my, 12, y0 + 360, 176, 16)) c.notifyMentions = !c.notifyMentions;
        for (int i = 0; i < 3; i++) if (Gfx.in(mx, my, 12 + i * 60, y0 + 402, 56, 16)) c.heldSize = i;
        fItem.focused = Gfx.in(mx, my, 12, y0 + 436, 176, 16);
        fCmd.focused = Gfx.in(mx, my, 12, y0 + 480, 176, 16);
        if (Gfx.in(mx, my, 12, y0 + 500, 176, 16)) c.chatPingFallback = !c.chatPingFallback;
        PhoneConfig.save();
        return true;
    }

    private void applyCustom() {
        PhoneConfig c = PhoneConfig.get();
        int t = Wallpapers.parse(fTop.text, 0), b = Wallpapers.parse(fBottom.text, 0);
        if (t == 0 || b == 0) {
            status = "Use #RRGGBB";
            return;
        }
        c.customTop = fTop.text.startsWith("#") ? fTop.text : "#" + fTop.text;
        c.customBottom = fBottom.text.startsWith("#") ? fBottom.text : "#" + fBottom.text;
        c.wallpaper = -1;
        status = "Wallpaper applied";
    }

    private void commitText() {
        PhoneConfig c = PhoneConfig.get();
        if (fItem.focused) {
            c.offhandItem = fItem.text.trim();
            status = c.offhandItem.isEmpty() ? "Offhand item not required" : "Saved";
        }
        if (fCmd.focused) {
            if (fCmd.text.matches("[A-Za-z0-9_:]{1,24}")) {
                c.messageCommand = fCmd.text;
                status = "Saved";
            } else status = "Invalid command";
        }
        PhoneConfig.save();
    }

    @Override public void scroll(float a) { scroll = Math.max(0, Math.min(190, scroll - a * 24)); }

    @Override
    public void typed(char ch) {
        fTop.type(ch);
        fBottom.type(ch);
        fItem.type(ch);
        fCmd.type(ch);
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        fTop.key(key);
        fBottom.key(key);
        boolean e1 = fItem.key(key), e2 = fCmd.key(key);
        if (e1 || e2) commitText();
    }

    @Override
    public boolean back() {
        if (wantsText()) {
            fTop.focused = fBottom.focused = fItem.focused = fCmd.focused = false;
            return true;
        }
        return false;
    }
}
