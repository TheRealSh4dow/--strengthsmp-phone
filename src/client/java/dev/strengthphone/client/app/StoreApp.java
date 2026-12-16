package dev.strengthphone.client.app;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;

import java.util.HashMap;
import java.util.Map;

/** App Store: install/remove the games; system apps are always installed. */
public class StoreApp extends App {
    private static final int ROW = 46, TOP = 96;
    private final Map<String, Long> downloading = new HashMap<>();
    private float scroll;

    public StoreApp(PhoneScreen p) {
        super(p);
    }

    @Override public boolean lightStatus() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFFFFFFFF);
        long now = System.currentTimeMillis();
        PhoneConfig cfg = PhoneConfig.get();
        // finish downloads
        downloading.entrySet().removeIf(e -> {
            if (now - e.getValue() >= 1400) {
                if (!cfg.installed.contains(e.getKey())) cfg.installed.add(e.getKey());
                PhoneConfig.save();
                return true;
            }
            return false;
        });
        int y = TOP - (int) scroll;
        for (AppInfo a : Apps.ALL) {
            if (y > -ROW && y < H) {
                Icons.draw(g, a.id(), 14, y + 4, 34);
                Gfx.text(g, a.name(), 56, y + 8, 0xFF111111, 0.95f, false);
                Gfx.text(g, a.tagline(), 56, y + 20, 0xFF8E8E93, 0.62f, false);
                int bx = W - 62, by = y + 11;
                boolean hv = Gfx.in(mx, my, bx, by, 48, 18);
                if (downloading.containsKey(a.id())) {
                    float p = Math.min(1f, (now - downloading.get(a.id())) / 1400f);
                    Gfx.rrect(g, bx, by, 48, 18, 9, 0xFFE5E5EA);
                    Gfx.rrect(g, bx, by, Math.max(10, (int) (48 * p)), 18, 9, 0xFF0A84FF);
                    Gfx.textC(g, (int) (p * 100) + "%", bx + 24, by + 6, p > 0.5f ? 0xFFFFFFFF : 0xFF0A63D6, 0.7f, false);
                } else if (Apps.installed(a)) {
                    Gfx.button(g, bx, by, 48, 18, "OPEN", 0xFFE5E5EA, 0xFF0A63D6, hv);
                    if (!a.core()) Gfx.textC(g, "Remove", bx + 24, by + 22, 0xFFFF3B30, 0.55f, false);
                } else {
                    Gfx.button(g, bx, by, 48, 18, "GET", 0xFF0A84FF, 0xFFFFFFFF, hv);
                }
                g.fill(56, y + ROW - 2, W - 10, y + ROW - 1, 0xFFEDEDF0);
            }
            y += ROW;
        }
        g.fill(0, 0, W, TOP - 4, 0xFFFFFFFF);
        g.fill(0, H - 24, W, H, 0xFFFFFFFF);
        Gfx.text(g, "App Store", 14, 34, 0xFF000000, 1.8f, false);
        Gfx.rrectGrad(g, 12, 58, W - 24, 30, 12, 0xFF3A7BFF, 0xFF7A3AFF);
        Gfx.text(g, "Games are free to download.", 20, 69, 0xFFFFFFFF, 0.85f, false);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (my < TOP - 4 || my > H - 24) return true;
        PhoneConfig cfg = PhoneConfig.get();
        int i = (my - TOP + (int) scroll) / ROW;
        if (i < 0 || i >= Apps.ALL.size()) return true;
        AppInfo a = Apps.ALL.get(i);
        int y = TOP + i * ROW - (int) scroll;
        int bx = W - 62, by = y + 11;
        if (downloading.containsKey(a.id())) return true;
        if (Gfx.in(mx, my, bx, by, 48, 18)) {
            if (Apps.installed(a)) phone.launch(a, bx + 24, by + 9);
            else downloading.put(a.id(), System.currentTimeMillis());
        } else if (!a.core() && Apps.installed(a) && Gfx.in(mx, my, bx, by + 19, 48, 10)) {
            cfg.installed.remove(a.id());
            PhoneConfig.save();
        }
        return true;
    }

    @Override
    public void scroll(float a) {
        scroll = Math.max(0, Math.min(Math.max(0, Apps.ALL.size() * ROW - (H - 24 - TOP)), scroll - a * 24));
    }
}
