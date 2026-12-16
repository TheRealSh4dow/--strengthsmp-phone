package dev.strengthphone.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/** Base class of every phone app. Coordinates are phone-logical (0..W, 0..H). */
public abstract class App {
    public static final int W = 200, H = 420;
    protected final PhoneScreen phone;

    protected App(PhoneScreen phone) {
        this.phone = phone;
    }

    public abstract void render(GuiGraphics g, int mx, int my, float dt);

    public boolean click(int mx, int my, int button) { return false; }
    public void release(int mx, int my) {}
    public void drag(int mx, int my) {}
    public void scroll(float amount) {}
    public void key(int key, boolean down) {}
    public void typed(char c) {}
    public boolean wantsText() { return false; }
    /** true = white status bar (dark app background). */
    public boolean lightStatus() { return true; }
    /** true = the screen area is see-through (camera viewfinder). */
    public boolean transparent() { return false; }
    /** ESC pressed: return true if the app handled it (e.g. closed a sub page). */
    public boolean back() { return false; }
    public void onClose() {}
}
