package dev.strengthphone.client.app;

import dev.strengthphone.client.CallState;
import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.*;

public class ContactsApp extends App {
    private record C(String name, UUID id, PlayerInfo info, boolean online, boolean custom) {}

    private static final Map<String, List<String>> THREADS = new HashMap<>();
    private static final int ROW = 30, LIST_TOP = 92, LIST_BOTTOM = H - 24;

    private final List<C> list = new ArrayList<>();
    private final TextField search = new TextField();
    private final TextField msg = new TextField();
    private C selected;
    private float scroll;
    private long lastBuild;
    private boolean addRow;

    public ContactsApp(PhoneScreen p) {
        super(p);
        search.max = 16;
        msg.max = 120;
    }

    @Override public boolean lightStatus() { return false; }
    @Override public boolean wantsText() { return search.focused || msg.focused; }

    private void rebuild() {
        Minecraft mc = Minecraft.getInstance();
        PhoneConfig cfg = PhoneConfig.get();
        Map<String, C> m = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        String self = mc.player == null ? "" : mc.player.getName().getString();
        var conn = mc.getConnection();
        if (conn != null) for (PlayerInfo pi : conn.getOnlinePlayers()) {
            String n = pi.getProfile().name();
            if (!n.equalsIgnoreCase(self)) m.put(n, new C(n, pi.getProfile().id(), pi, true, false));
        }
        for (String n : cfg.customContacts) m.putIfAbsent(n, new C(n, null, null, false, true));
        for (String n : cfg.favorites) m.putIfAbsent(n, new C(n, null, null, false, true));
        list.clear();
        String f = search.text.toLowerCase();
        for (C c : m.values()) if (f.isEmpty() || c.name.toLowerCase().contains(f)) list.add(c);
        list.sort(Comparator.comparing((C c) -> !cfg.favorites.contains(c.name)));
        addRow = !search.text.isEmpty() && search.text.matches("[A-Za-z0-9_]{3,16}")
                && !m.containsKey(search.text) && !search.text.equalsIgnoreCase(self);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        if (System.currentTimeMillis() - lastBuild > 500) {
            lastBuild = System.currentTimeMillis();
            rebuild();
        }
        g.fill(0, 0, W, H, 0xFFF2F2F7);
        if (selected == null) renderList(g, mx, my);
        else renderDetail(g, mx, my);
    }

    private int rows() { return list.size() + (addRow ? 1 : 0); }

    private void renderList(GuiGraphics g, int mx, int my) {
        PhoneConfig cfg = PhoneConfig.get();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows() * ROW - (LIST_BOTTOM - LIST_TOP))));
        for (int i = 0; i < list.size(); i++) {
            int y = LIST_TOP + i * ROW - (int) scroll;
            if (y < LIST_TOP - ROW || y > LIST_BOTTOM) continue;
            C c = list.get(i);
            boolean hover = Gfx.in(mx, my, 8, y, W - 16, ROW) && my > LIST_TOP && my < LIST_BOTTOM;
            Gfx.rrect(g, 8, y, W - 16, ROW - 2, 8, hover ? 0xFFE5E5EA : 0xFFFFFFFF);
            Gfx.avatar(g, c.name, c.info, 14, y + 3, 22);
            Gfx.text(g, c.name, 44, y + 6, 0xFF111111, 0.9f, false);
            Gfx.text(g, c.online ? "online" : "offline", 44, y + 16, c.online ? 0xFF2FA84F : 0xFF8E8E93, 0.65f, false);
            if (cfg.favorites.contains(c.name)) Gfx.text(g, "*", W - 26, y + 8, 0xFFFFB300, 1.2f, false);
        }
        if (addRow) {
            int y = LIST_TOP + list.size() * ROW - (int) scroll;
            Gfx.rrect(g, 8, y, W - 16, ROW - 2, 8, 0xFFDDEBFF);
            Gfx.text(g, "+ Add \"" + search.text + "\" to contacts", 16, y + 10, 0xFF0A63D6, 0.85f, false);
        } else if (list.isEmpty()) {
            Gfx.textC(g, "No one else is online.", W / 2f, LIST_TOP + 20, 0xFF8E8E93, 0.85f, false);
            Gfx.textC(g, "Type a name above to add a friend.", W / 2f, LIST_TOP + 34, 0xFF8E8E93, 0.75f, false);
        }
        // opaque header/footer drawn last (painter's algorithm instead of scissor)
        g.fill(0, 0, W, LIST_TOP - 2, 0xFFF2F2F7);
        g.fill(0, LIST_BOTTOM, W, H, 0xFFF2F2F7);
        Gfx.text(g, "Contacts", 14, 34, 0xFF000000, 1.9f, false);
        search.draw(g, 10, 66, W - 20, 18, "Search or add a player", 0xFFE3E3E8, 0xFF000000, 0xFF8E8E93);
    }

    private void renderDetail(GuiGraphics g, int mx, int my) {
        PhoneConfig cfg = PhoneConfig.get();
        C c = selected;
        Gfx.text(g, "< Contacts", 12, 32, Gfx.in(mx, my, 8, 28, 70, 16) ? 0xFF0A4FA8 : 0xFF0A63D6, 0.95f, false);
        Gfx.avatar(g, c.name, c.info, W / 2 - 30, 50, 60);
        Gfx.textC(g, c.name, W / 2f, 116, 0xFF000000, 1.4f, false);
        Gfx.textC(g, c.online ? "online on this server" : "not on this server", W / 2f, 132,
                c.online ? 0xFF2FA84F : 0xFF8E8E93, 0.8f, false);

        int by = 150;
        boolean fav = cfg.favorites.contains(c.name);
        circleBtn(g, 36, by, "msg", 0xFF0A84FF, mx, my);
        circleBtn(g, 100, by, "ft", c.online ? 0xFF30B454 : 0xFFA5D6B0, mx, my);
        circleBtn(g, 164, by, "fav", fav ? 0xFFFFB300 : 0xFFB0B0B8, mx, my);
        Gfx.textC(g, "Message", 36, by + 40, 0xFF444444, 0.7f, false);
        Gfx.textC(g, "FaceTime", 100, by + 40, 0xFF444444, 0.7f, false);
        Gfx.textC(g, fav ? "Favorited" : "Favorite", 164, by + 40, 0xFF444444, 0.7f, false);

        List<String> thread = THREADS.getOrDefault(c.name.toLowerCase(), List.of());
        int y = 212;
        Gfx.text(g, "Messages via /" + cfg.messageCommand, 14, y - 2, 0xFF8E8E93, 0.65f, false);
        y += 10;
        int start = Math.max(0, thread.size() - 5);
        for (int i = start; i < thread.size(); i++) {
            List<String> lines = Gfx.wrap(thread.get(i), 120, 0.8f);
            int h = lines.size() * 9 + 6;
            int w = 0;
            for (String s : lines) w = Math.max(w, (int) Gfx.textW(s, 0.8f));
            Gfx.rrect(g, W - 14 - w - 12, y, w + 12, h, 8, 0xFF0A84FF);
            for (int j = 0; j < lines.size(); j++) Gfx.text(g, lines.get(j), W - 14 - w - 6, y + 4 + j * 9, 0xFFFFFFFF, 0.8f, false);
            y += h + 3;
        }
        if (c.custom && !c.online && cfg.customContacts.contains(c.name))
            Gfx.textC(g, "Remove contact", W / 2f, H - 66, 0xFFFF3B30, 0.8f, false);
        msg.draw(g, 10, H - 50, W - 20, 20, "Message", 0xFFFFFFFF, 0xFF000000, 0xFF8E8E93);
        Gfx.textC(g, "Press Enter to send", W / 2f, H - 27, 0xFF8E8E93, 0.6f, false);
    }

    private void circleBtn(GuiGraphics g, int cx, int y, String icon, int color, int mx, int my) {
        boolean hover = Gfx.in(mx, my, cx - 18, y, 36, 36);
        Gfx.circle(g, cx, y + 18, 18, hover ? Gfx.lerp(color, 0xFFFFFFFF, 0.2f) : color);
        switch (icon) {
            case "msg" -> {
                Gfx.rrect(g, cx - 9, y + 10, 18, 12, 5, 0xFFFFFFFF);
                g.fill(cx - 7, y + 21, cx - 3, y + 25, 0xFFFFFFFF);
            }
            case "ft" -> Icons.draw(g, "facetime", cx - 10, y + 8, 20);
            default -> Gfx.textC(g, "*", cx, y + 8, 0xFFFFFFFF, 2.4f, false);
        }
    }

    @Override
    public boolean click(int mx, int my, int b) {
        PhoneConfig cfg = PhoneConfig.get();
        if (selected == null) {
            search.focused = Gfx.in(mx, my, 10, 66, W - 20, 18);
            if (my >= LIST_TOP && my < LIST_BOTTOM) {
                int i = (my - LIST_TOP + (int) scroll) / ROW;
                if (i >= 0 && i < list.size()) {
                    selected = list.get(i);
                    search.focused = false;
                    msg.text = "";
                    msg.focused = true;
                } else if (addRow && i == list.size()) {
                    cfg.customContacts.add(search.text);
                    PhoneConfig.save();
                    search.text = "";
                    rebuild();
                }
            }
            return true;
        }
        C c = selected;
        msg.focused = Gfx.in(mx, my, 10, H - 50, W - 20, 20);
        if (Gfx.in(mx, my, 8, 28, 70, 16)) back();
        else if (Gfx.in(mx, my, 18, 150, 36, 36)) msg.focused = true;
        else if (Gfx.in(mx, my, 82, 150, 36, 36) && c.online && c.id != null) {
            CallState.call(c.id, c.name);
            phone.launchId("facetime");
        } else if (Gfx.in(mx, my, 146, 150, 36, 36)) {
            if (!cfg.favorites.remove(c.name)) cfg.favorites.add(c.name);
            PhoneConfig.save();
        } else if (c.custom && Gfx.in(mx, my, 40, H - 70, 120, 12) && cfg.customContacts.contains(c.name)) {
            cfg.customContacts.remove(c.name);
            cfg.favorites.remove(c.name);
            PhoneConfig.save();
            selected = null;
            rebuild();
        }
        return true;
    }

    @Override public void scroll(float a) { if (selected == null) scroll -= a * 24; }

    @Override
    public void typed(char c) {
        search.type(c);
        msg.type(c);
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        search.key(key);
        if (msg.key(key) && selected != null && !msg.text.isBlank()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.connection.sendCommand(PhoneConfig.get().messageCommand + " " + selected.name + " " + msg.text);
                THREADS.computeIfAbsent(selected.name.toLowerCase(), k -> new ArrayList<>()).add(msg.text);
            }
            msg.text = "";
        }
    }

    @Override
    public boolean back() {
        if (selected != null) {
            selected = null;
            msg.focused = false;
            return true;
        }
        if (search.focused || !search.text.isEmpty()) {
            search.focused = false;
            search.text = "";
            return true;
        }
        return false;
    }
}
