package dev.strengthphone.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.ArrayList;
import java.util.List;

/** Drawing helpers: rounded rects, circles, lines, scaled text, faces. All coordinates are phone-logical. */
public final class Gfx {
    private Gfx() {}

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public static int lerp(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >>> s) & 255, cb = (b >>> s) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << s;
        }
        return r;
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    private static int inset(int r, int edgeRow) {
        if (edgeRow >= r) return 0;
        double d = r - edgeRow - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
    }

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int j = 0; j < r; j++) {
            int in = inset(r, j);
            g.fill(x + in, y + j, x + w - in, y + j + 1, c);
            g.fill(x + in, y + h - 1 - j, x + w - in, y + h - j, c);
        }
        if (h - 2 * r > 0) g.fill(x, y + r, x + w, y + h - r, c);
    }

    public static void rrectGrad(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int j = 0; j < h; j++) {
            int in = inset(r, Math.min(j, h - 1 - j));
            g.fill(x + in, y + j, x + w - in, y + j + 1, lerp(top, bottom, h > 1 ? j / (float) (h - 1) : 0));
        }
    }

    public static void circle(GuiGraphics g, int cx, int cy, int rad, int c) {
        rrect(g, cx - rad, cy - rad, rad * 2, rad * 2, rad, c);
    }

    public static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int c, int t) {
        int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx - dy;
        int off = t / 2;
        while (true) {
            g.fill(x0 - off, y0 - off, x0 - off + t, y0 - off + t, c);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }

    public static void text(GuiGraphics g, String s, float x, float y, int color, float scale, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font(), s, 0, 0, color, shadow);
        g.pose().popMatrix();
    }

    public static float textW(String s, float scale) {
        return font().width(s) * scale;
    }

    /** Horizontally centred text around cx. */
    public static void textC(GuiGraphics g, String s, float cx, float y, int color, float scale, boolean shadow) {
        text(g, s, cx - textW(s, scale) / 2f, y, color, scale, shadow);
    }

    public static void textR(GuiGraphics g, String s, float rx, float y, int color, float scale) {
        text(g, s, rx - textW(s, scale), y, color, scale, false);
    }

    public static List<String> wrap(String s, float maxW, float scale) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : s.split(" ")) {
            String t = cur.length() == 0 ? w : cur + " " + w;
            if (textW(t, scale) > maxW && cur.length() > 0) {
                out.add(cur.toString());
                cur = new StringBuilder(w);
            } else cur = new StringBuilder(t);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    public static void button(GuiGraphics g, int x, int y, int w, int h, String label, int bg, int fg, boolean hover) {
        rrect(g, x, y, w, h, h / 2, hover ? lerp(bg, 0xFFFFFFFF, 0.15f) : bg);
        textC(g, label, x + w / 2f, y + (h - 8 * 0.85f) / 2f + 0.5f, fg, 0.85f, false);
    }

    /** Player head if we have the tab-list entry, otherwise a coloured initial. */
    public static void avatar(GuiGraphics g, String name, PlayerInfo info, int x, int y, int size) {
        if (info != null) {
            PlayerFaceRenderer.draw(g, info.getSkin(), x, y, size);
            return;
        }
        int hue = Math.abs(name.hashCode());
        int c = 0xFF000000 | (60 + hue % 140) << 16 | (60 + (hue / 7) % 140) << 8 | (80 + (hue / 13) % 120);
        circle(g, x + size / 2, y + size / 2, size / 2, c);
        String ini = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        float sc = size / 18f;
        textC(g, ini, x + size / 2f, y + size / 2f - 4 * sc, 0xFFFFFFFF, sc, false);
    }
}
