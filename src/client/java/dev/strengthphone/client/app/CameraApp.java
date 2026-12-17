package dev.strengthphone.client.app;

import dev.strengthphone.client.CameraJob;
import dev.strengthphone.client.ui.*;
import dev.strengthphone.client.video.PovCapture;
import dev.strengthphone.client.video.VideoView;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Camera: a live viewfinder of YOUR point of view (the clean game view, without the phone on top), a shutter that saves
 * a full-resolution screenshot (optionally HUD-free, with a timer, in selfie view) and an in-session photo gallery.
 */
public class CameraApp extends App {
    private static final int TOP = 34, BOTTOM = 334;
    private static final int[] TIMERS = {0, 3, 10};
    private static final List<int[]> GALLERY = new ArrayList<>();
    private int timerIdx;
    private boolean selfie, hideHud = true, shooting;
    private enum Mode { CAMERA, GALLERY, VIEW }
    private Mode mode = Mode.CAMERA;
    private int viewing;
    private float scroll;
    private long flashUntil;
    private final CameraType original;

    public CameraApp(PhoneUI p) {
        super(p);
        original = Minecraft.getInstance().options.getCameraType();
    }

    @Override public boolean keepAlive() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        if (shooting && !CameraJob.busy()) { shooting = false; selfie = false; }
        g.fill(0, 0, W, H, 0xFF000000);
        switch (mode) {
            case CAMERA -> camera(g, mx, my);
            case GALLERY -> gallery(g, mx, my);
            default -> view(g, mx, my);
        }
    }

    private void camera(GuiGraphics g, int mx, int my) {
        PovCapture.wantPreview();
        if (PovCapture.fresh()) VideoView.draw(g, PovCapture.latest, 0, TOP, W, BOTTOM - TOP, false);
        else {
            Gfx.textC(g, "Starting camera...", W / 2f, 180, 0xFF9A90B8, 0.9f, false);
            Gfx.textC(g, "(shows your view once you are in a world)", W / 2f, 194, 0xFF6F6590, 0.65f, false);
        }
        int vh = BOTTOM - TOP;
        for (int i = 1; i < 3; i++) {                                   // rule of thirds
            g.fill(W * i / 3, TOP, W * i / 3 + 1, BOTTOM, 0x33FFFFFF);
            g.fill(0, TOP + vh * i / 3, W, TOP + vh * i / 3 + 1, 0x33FFFFFF);
        }
        chip(g, 8, 44, 58, "Timer " + (TIMERS[timerIdx] == 0 ? "off" : TIMERS[timerIdx] + "s"), timerIdx != 0);
        chip(g, 71, 44, 58, hideHud ? "HUD hidden" : "HUD shown", hideHud);
        chip(g, 134, 44, 58, selfie ? "Selfie" : "Rear view", selfie);

        // bottom bar
        Gfx.textC(g, "PHOTO", W / 2f, BOTTOM + 6, 0xFFFFD60A, 0.8f, false);
        int cy = H - 42;
        boolean hv = Gfx.in(mx, my, W / 2 - 26, cy - 26, 52, 52);
        Gfx.circle(g, W / 2, cy, 26, 0xFFFFFFFF);
        Gfx.circle(g, W / 2, cy, 22, 0xFF000000);
        Gfx.circle(g, W / 2, cy, 19, hv ? 0xFFE0E0E0 : 0xFFFFFFFF);
        // gallery thumbnail
        Gfx.rrect(g, 16, cy - 20, 34, 40, 6, 0xFF2A1A44);
        if (!GALLERY.isEmpty()) VideoView.draw(g, GALLERY.get(GALLERY.size() - 1), 17, cy - 19, 32, 38, false);
        else Gfx.textC(g, "Photos", 33, cy - 4, 0xFF9A90B8, 0.55f, false);
        Gfx.textC(g, CameraJob.photos + " saved", W - 40, cy - 4, 0xFF9A90B8, 0.65f, false);
        if (System.currentTimeMillis() < flashUntil) g.fill(0, 0, W, H, 0xAAFFFFFF);
    }

    private void chip(GuiGraphics g, int x, int y, int w, String s, boolean on) {
        Gfx.rrect(g, x, y - 7, w, 14, 7, on ? 0xFFFFD60A : 0xAA000000);
        Gfx.textC(g, s, x + w / 2f, y - 4, on ? 0xFF000000 : 0xFFFFFFFF, 0.6f, false);
    }

    private void gallery(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0xFF120A20);
        int rows = (GALLERY.size() + 2) / 3;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows * 92 - 300)));
        for (int i = 0; i < GALLERY.size(); i++) {
            int x = 10 + (i % 3) * 63, y = 62 + (i / 3) * 92 - (int) scroll;
            if (y < 40 || y > H - 26) continue;
            VideoView.draw(g, GALLERY.get(GALLERY.size() - 1 - i), x, y, 58, 87, false);
        }
        if (GALLERY.isEmpty()) Gfx.textC(g, "No photos yet", W / 2f, 200, 0xFF9A90B8, 0.9f, false);
        g.fill(0, 0, W, 56, 0xFF120A20);
        Gfx.text(g, "Photos", 14, 34, 0xFFFFFFFF, 1.5f, false);
        Gfx.button(g, W - 64, 34, 50, 16, "Camera", 0xFF8B3DFF, 0xFFFFFFFF, Gfx.in(mx, my, W - 64, 34, 50, 16));
        Gfx.textC(g, "Full-size copies are in your screenshots folder", W / 2f, H - 36, 0xFF6F6590, 0.6f, false);
    }

    private void view(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, W, H, 0xFF000000);
        if (viewing >= 0 && viewing < GALLERY.size())
            VideoView.draw(g, GALLERY.get(GALLERY.size() - 1 - viewing), 0, TOP, W, BOTTOM - TOP, false);
        Gfx.button(g, 10, 344, 80, 18, "< Photos", 0xFF3A2466, 0xFFFFFFFF, Gfx.in(mx, my, 10, 344, 80, 18));
        Gfx.button(g, W - 90, 344, 80, 18, "Delete", 0xFFB3261E, 0xFFFFFFFF, Gfx.in(mx, my, W - 90, 344, 80, 18));
    }

    @Override
    public boolean click(int mx, int my, int b) {
        Minecraft mc = Minecraft.getInstance();
        if (mode == Mode.GALLERY) {
            if (Gfx.in(mx, my, W - 64, 34, 50, 16)) mode = Mode.CAMERA;
            else for (int i = 0; i < GALLERY.size(); i++) {
                int x = 10 + (i % 3) * 63, y = 62 + (i / 3) * 92 - (int) scroll;
                if (my > 56 && my < H - 26 && Gfx.in(mx, my, x, y, 58, 87)) { viewing = i; mode = Mode.VIEW; }
            }
            return true;
        }
        if (mode == Mode.VIEW) {
            if (Gfx.in(mx, my, 10, 344, 80, 18)) mode = Mode.GALLERY;
            else if (Gfx.in(mx, my, W - 90, 344, 80, 18)) {
                if (viewing >= 0 && viewing < GALLERY.size()) GALLERY.remove(GALLERY.size() - 1 - viewing);
                mode = Mode.GALLERY;
            }
            return true;
        }
        int cy = H - 42;
        if (Gfx.in(mx, my, 8, 37, 58, 14)) timerIdx = (timerIdx + 1) % TIMERS.length;
        else if (Gfx.in(mx, my, 71, 37, 58, 14)) hideHud = !hideHud;
        else if (Gfx.in(mx, my, 134, 37, 58, 14)) {
            selfie = !selfie;
            mc.options.setCameraType(selfie ? CameraType.THIRD_PERSON_FRONT : original);   // live selfie preview
        } else if (Gfx.in(mx, my, 14, cy - 22, 38, 44)) mode = Mode.GALLERY;
        else if (Gfx.in(mx, my, W / 2 - 26, cy - 26, 52, 52) && !CameraJob.busy()) {
            if (PovCapture.fresh()) {                                   // keep a copy in the in-phone gallery
                GALLERY.add(PovCapture.latest.clone());
                while (GALLERY.size() > 24) GALLERY.remove(0);
            }
            flashUntil = System.currentTimeMillis() + 150;
            shooting = true;
            CameraJob.start(mc, TIMERS[timerIdx] * 20, hideHud, original);
        }
        return true;
    }

    @Override
    public void scroll(float a) {
        scroll -= a * 24;
    }

    @Override
    public boolean back() {
        if (mode == Mode.VIEW) { mode = Mode.GALLERY; return true; }
        if (mode == Mode.GALLERY) { mode = Mode.CAMERA; return true; }
        return false;
    }

    @Override
    public void onClose() {
        if (!shooting) Minecraft.getInstance().options.setCameraType(original);
    }
}
