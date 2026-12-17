package dev.strengthphone.client.app;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Notes saved in config/strengthphone.json. */
public class NotesApp extends App {
    private int editing = -1;
    private StringBuilder text = new StringBuilder();
    private float scroll;

    public NotesApp(PhoneUI p) {
        super(p);
    }

    @Override public boolean wantsText() { return editing >= 0; }

    private List<String> notes() { return PhoneConfig.get().notes; }

    private void save() {
        if (editing < 0) return;
        List<String> n = notes();
        if (editing < n.size()) {
            if (text.toString().isBlank()) n.remove(editing); else n.set(editing, text.toString());
        }
        PhoneConfig.save();
        editing = -1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFFFFF8D6);
        if (editing < 0) list(g, mx, my);
        else edit(g, mx, my);
    }

    private void list(GuiGraphics g, int mx, int my) {
        List<String> n = notes();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, n.size() * 40 - 300)));
        for (int i = 0; i < n.size(); i++) {
            int y = 72 + i * 40 - (int) scroll;
            if (y < 60 || y > H - 40) continue;
            String[] lines = n.get(i).split("\n", 2);
            boolean hv = Gfx.in(mx, my, 10, y, W - 20, 36);
            Gfx.rrect(g, 10, y, W - 20, 36, 10, hv ? 0xFFFFE9A0 : 0xFFFFFFFF);
            Gfx.text(g, clip(lines[0], W - 40), 18, y + 7, 0xFF222222, 0.9f, false);
            Gfx.text(g, clip(lines.length > 1 ? lines[1].replace('\n', ' ') : "No additional text", W - 40), 18, y + 20, 0xFF8E8E93, 0.7f, false);
        }
        if (n.isEmpty()) Gfx.textC(g, "No notes yet", W / 2f, 150, 0xFF8E8E93, 0.9f, false);
        g.fill(0, 0, W, 62, 0xFFFFF8D6);
        Gfx.text(g, "Notes", 14, 30, 0xFF222222, 1.8f, false);
        Gfx.button(g, W - 64, 36, 50, 16, "+ New", 0xFFE0A800, 0xFFFFFFFF, Gfx.in(mx, my, W - 64, 36, 50, 16));
    }

    private static String clip(String s, float w) {
        while (s.length() > 1 && Gfx.textW(s, 0.9f) > w) s = s.substring(0, s.length() - 1);
        return s;
    }

    private void edit(GuiGraphics g, int mx, int my) {
        Gfx.text(g, "< Notes", 12, 32, Gfx.in(mx, my, 8, 28, 60, 16) ? 0xFF8A6A00 : 0xFFB38600, 0.95f, false);
        Gfx.button(g, W - 64, 30, 52, 16, "Delete", 0xFFB3261E, 0xFFFFFFFF, Gfx.in(mx, my, W - 64, 30, 52, 16));
        int y = 60;
        String all = text + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : " ");
        for (String para : all.split("\n", -1)) {
            for (String l : Gfx.wrap(para.isEmpty() ? " " : para, W - 28, 0.9f)) {
                if (y < H - 30) Gfx.text(g, l, 14, y, 0xFF222222, 0.9f, false);
                y += 11;
            }
        }
        Gfx.text(g, "Type to write. Enter = new line. Esc/back saves.", 14, H - 38, 0xFFB0A070, 0.6f, false);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        if (editing < 0) {
            if (Gfx.in(mx, my, W - 64, 36, 50, 16)) {
                notes().add("");
                editing = notes().size() - 1;
                text = new StringBuilder();
            } else {
                for (int i = 0; i < notes().size(); i++) {
                    int y = 72 + i * 40 - (int) scroll;
                    if (my > 62 && my < H - 40 && Gfx.in(mx, my, 10, y, W - 20, 36)) {
                        editing = i;
                        text = new StringBuilder(notes().get(i));
                    }
                }
            }
        } else if (Gfx.in(mx, my, 8, 28, 60, 16)) save();
        else if (Gfx.in(mx, my, W - 64, 30, 52, 16)) {
            if (editing < notes().size()) notes().remove(editing);
            PhoneConfig.save();
            editing = -1;
        }
        return true;
    }

    @Override public void scroll(float a) { scroll -= a * 24; }

    @Override
    public void typed(char c) {
        if (editing >= 0 && c >= 32 && text.length() < 800) text.append(c);
    }

    @Override
    public void key(int key, boolean down) {
        if (!down || editing < 0) return;
        if (key == GLFW.GLFW_KEY_BACKSPACE && text.length() > 0) text.setLength(text.length() - 1);
        else if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && text.length() < 800) text.append('\n');
    }

    @Override
    public boolean back() {
        if (editing >= 0) { save(); return true; }
        return false;
    }

    @Override
    public void onClose() { save(); }
}
