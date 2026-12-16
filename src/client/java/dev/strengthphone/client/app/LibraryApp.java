package dev.strengthphone.client.app;

import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** App Library: installed apps grouped into category cards, plus search. */
public class LibraryApp extends App {
    private final TextField search = new TextField();
    private float scroll;
    private final List<Object[]> hits = new ArrayList<>(); // {AppInfo, x, y}

    public LibraryApp(PhoneScreen p) {
        super(p);
        search.max = 20;
    }

    @Override public boolean lightStatus() { return false; }
    @Override public boolean wantsText() { return search.focused; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFFE9EAF0);
        hits.clear();
        String f = search.text.toLowerCase();
        int top = 92;
        if (!f.isEmpty()) {
            int y = top - (int) scroll;
            for (AppInfo a : Apps.ALL) {
                if (!Apps.installed(a) || !a.name().toLowerCase().contains(f)) continue;
                Gfx.rrect(g, 10, y, W - 20, 36, 10, Gfx.in(mx, my, 10, y, W - 20, 36) ? 0xFFDCDDE4 : 0xFFFFFFFF);
                Icons.draw(g, a.id(), 16, y + 3, 30);
                Gfx.text(g, a.name(), 54, y + 8, 0xFF111111, 0.95f, false);
                Gfx.text(g, a.category(), 54, y + 20, 0xFF8E8E93, 0.7f, false);
                hits.add(new Object[]{a, 16, y + 3, 30});
                y += 40;
            }
            if (hits.isEmpty()) Gfx.textC(g, "No apps found", W / 2f, top + 20, 0xFF8E8E93, 0.9f, false);
        } else {
            String[] cats = {"Social", "Utilities", "Games"};
            int y = top - (int) scroll;
            for (String cat : cats) {
                List<AppInfo> apps = new ArrayList<>();
                for (AppInfo a : Apps.ALL) if (a.category().equals(cat) && Apps.installed(a)) apps.add(a);
                if (apps.isEmpty()) continue;
                int rows = (apps.size() + 1) / 2;
                int h = 22 + rows * 46;
                Gfx.rrect(g, 10, y, W - 20, h, 14, 0xFFFFFFFF);
                Gfx.text(g, cat, 18, y + 7, 0xFF3C3C43, 0.85f, false);
                for (int i = 0; i < apps.size(); i++) {
                    int ax = 24 + (i % 2) * 80, ay = y + 22 + (i / 2) * 46;
                    boolean hv = Gfx.in(mx, my, ax - 4, ay - 2, 44, 44);
                    if (hv) Gfx.rrect(g, ax - 4, ay - 2, 44, 44, 12, 0xFFE3E4EA);
                    Icons.draw(g, apps.get(i).id(), ax, ay, 36);
                    Gfx.textC(g, apps.get(i).name(), ax + 18, ay + 37, 0xFF333333, 0.55f, false);
                    hits.add(new Object[]{apps.get(i), ax, ay, 36});
                }
                y += h + 8;
            }
        }
        g.fill(0, 0, W, top - 4, 0xFFE9EAF0);
        g.fill(0, H - 24, W, H, 0xFFE9EAF0);
        Gfx.text(g, "App Library", 14, 34, 0xFF000000, 1.8f, false);
        search.draw(g, 10, 64, W - 20, 18, "Search apps", 0xFFD9DAE1, 0xFF000000, 0xFF8E8E93);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        search.focused = Gfx.in(mx, my, 10, 64, W - 20, 18);
        if (my >= 88 && my < H - 24)
            for (Object[] h : hits) {
                int x = (int) h[1], y = (int) h[2], s = (int) h[3];
                if (Gfx.in(mx, my, x - 4, y - 2, s + 8, s + 8)) {
                    phone.launch((AppInfo) h[0], x + s / 2, y + s / 2);
                    return true;
                }
            }
        return true;
    }

    @Override public void scroll(float a) { scroll = Math.max(0, Math.min(200, scroll - a * 24)); }
    @Override public void typed(char c) { search.type(c); }
    @Override public void key(int key, boolean down) { if (down) search.key(key); }

    @Override
    public boolean back() {
        if (search.focused || !search.text.isEmpty()) {
            search.text = "";
            search.focused = false;
            return true;
        }
        return false;
    }
}
