package dev.strengthphone.client.app;

import dev.strengthphone.client.CameraJob;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Camera: the middle of the screen is see-through, so you frame the shot through the real game view.
 * Shutter closes the phone and saves a normal screenshot (optionally HUD-free, with a timer, in selfie view).
 */
public class CameraApp extends App {
    private static final int TOP = 40, BOTTOM = H - 112;
    private static final int[] TIMERS = {0, 3, 10};
    private int timerIdx;
    private boolean selfie, hideHud = true, shooting;
    private final CameraType original;

    public CameraApp(PhoneUI p) {
        super(p);
        original = Minecraft.getInstance().options.getCameraType();
    }

    @Override public boolean transparent() { return true; }
    @Override public boolean keepAlive() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        if (shooting && !CameraJob.busy()) { shooting = false; selfie = false; }   // shot finished, job restored the view
        g.fill(0, 0, W, TOP, 0xFF000000);
        g.fill(0, BOTTOM, W, H, 0xFF000000);
        // viewfinder overlay: rule-of-thirds grid and corner brackets
        int vh = BOTTOM - TOP;
        for (int i = 1; i < 3; i++) {
            g.fill(W * i / 3, TOP, W * i / 3 + 1, BOTTOM, 0x33FFFFFF);
            g.fill(0, TOP + vh * i / 3, W, TOP + vh * i / 3 + 1, 0x33FFFFFF);
        }
        int[][] cs = {{6, TOP + 6, 1, 1}, {W - 6, TOP + 6, -1, 1}, {6, BOTTOM - 6, 1, -1}, {W - 6, BOTTOM - 6, -1, -1}};
        for (int[] c : cs) {
            g.fill(Math.min(c[0], c[0] + c[2] * 14), c[1], Math.max(c[0], c[0] + c[2] * 14) + 1, c[1] + 1, 0xCCFFFFFF);
            g.fill(c[0], Math.min(c[1], c[1] + c[3] * 14), c[0] + 1, Math.max(c[1], c[1] + c[3] * 14) + 1, 0xCCFFFFFF);
        }
        // top chips
        chip(g, 10, 22, 56, "Timer " + (TIMERS[timerIdx] == 0 ? "off" : TIMERS[timerIdx] + "s"), timerIdx != 0, mx, my);
        chip(g, 72, 22, 56, hideHud ? "HUD hidden" : "HUD shown", hideHud, mx, my);
        chip(g, 134, 22, 56, selfie ? "Selfie" : "Rear view", selfie, mx, my);

        Gfx.textC(g, "PHOTO", W / 2f, BOTTOM + 8, 0xFFFFD60A, 0.85f, false);
        Gfx.textC(g, CameraJob.photos + " photo(s) this session", W / 2f, BOTTOM + 22, 0xFF8E8E93, 0.7f, false);
        int cy = BOTTOM + 58;
        boolean hover = Gfx.in(mx, my, W / 2 - 26, cy - 26, 52, 52);
        Gfx.circle(g, W / 2, cy, 26, 0xFFFFFFFF);
        Gfx.circle(g, W / 2, cy, 22, hover ? 0xFFDDDDDD : 0xFFFFFFFF);
        Gfx.circle(g, W / 2, cy, 19, 0xFF000000);
        Gfx.circle(g, W / 2, cy, 17, hover ? 0xFFE8E8E8 : 0xFFFFFFFF);
        Gfx.textC(g, "Saved to your screenshots folder", W / 2f, H - 22, 0xFF6C6C70, 0.6f, false);
    }

    private void chip(GuiGraphics g, int x, int y, int w, String s, boolean on, int mx, int my) {
        Gfx.rrect(g, x, y - 8, w, 14, 7, on ? 0xFFFFD60A : 0x99000000);
        Gfx.textC(g, s, x + w / 2f, y - 5, on ? 0xFF000000 : 0xFFFFFFFF, 0.6f, false);
    }

    @Override
    public boolean click(int mx, int my, int b) {
        Minecraft mc = Minecraft.getInstance();
        if (Gfx.in(mx, my, 10, 14, 56, 14)) timerIdx = (timerIdx + 1) % TIMERS.length;
        else if (Gfx.in(mx, my, 72, 14, 56, 14)) hideHud = !hideHud;
        else if (Gfx.in(mx, my, 134, 14, 56, 14)) {
            selfie = !selfie;
            mc.options.setCameraType(selfie ? CameraType.THIRD_PERSON_FRONT : original);   // live selfie preview
        } else if (Gfx.in(mx, my, W / 2 - 26, BOTTOM + 32, 52, 52) && !CameraJob.busy()) {
            shooting = true;
            CameraJob.start(mc, TIMERS[timerIdx] * 20, hideHud, original);
        }
        return true;
    }

    @Override
    public void onClose() {
        // if a shot is pending the job restores the camera itself afterwards
        if (!shooting) Minecraft.getInstance().options.setCameraType(original);
    }
}
