package dev.strengthphone.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

public class TextField {
    public String text = "";
    public boolean focused;
    public int max = 100;

    public void type(char c) {
        if (focused && c >= 32 && c != 127 && text.length() < max) text += c;
    }

    /** Returns true when Enter was pressed. */
    public boolean key(int key) {
        if (!focused) return false;
        if (key == GLFW.GLFW_KEY_BACKSPACE && !text.isEmpty()) text = text.substring(0, text.length() - 1);
        return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
    }

    public void draw(GuiGraphics g, int x, int y, int w, int h, String placeholder, int bg, int fg, int hint) {
        Gfx.rrect(g, x, y, w, h, h / 2, bg);
        String shown = text;
        while (shown.length() > 1 && Gfx.textW(shown, 0.85f) > w - 16) shown = shown.substring(1);
        float ty = y + (h - 7) / 2f;
        if (text.isEmpty() && !focused) Gfx.text(g, placeholder, x + 8, ty, hint, 0.85f, false);
        else {
            Gfx.text(g, shown, x + 8, ty, fg, 0.85f, false);
            if (focused && (System.currentTimeMillis() / 500) % 2 == 0)
                g.fill((int) (x + 8 + Gfx.textW(shown, 0.85f)), y + 3, (int) (x + 9 + Gfx.textW(shown, 0.85f)), y + h - 3, fg);
        }
    }
}
