package dev.strengthphone.client.video;

import dev.strengthphone.client.CallState;
import dev.strengthphone.client.PhoneConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.resources.Identifier;

/**
 * Captures YOUR point of view as a tiny portrait frame (64x96). The capture runs from a HUD element registered before
 * every vanilla element, i.e. after the 3D world is drawn but before any GUI (including the phone) is drawn on top,
 * so the frame is the clean game view. Used by the Camera viewfinder and by FaceTime video.
 */
public final class PovCapture {
    public static final int FW = 64, FH = 96;
    public static volatile int[] latest;        // 0xRRGGBB per pixel
    public static volatile long latestAt;
    private static volatile long previewUntil;
    private static long lastCap;
    private static volatile boolean busy;

    private PovCapture() {}

    public static void init() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath("strengthphone", "pov_capture"), (g, tick) -> onHud());
    }

    /** The camera app calls this every frame it wants live preview. */
    public static void wantPreview() {
        previewUntil = System.currentTimeMillis() + 500;
    }

    public static boolean fresh() {
        return latest != null && System.currentTimeMillis() - latestAt < 1500;
    }

    private static void onHud() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        boolean call = CallState.phase == CallState.Phase.CONNECTED && CallState.camOn;
        boolean preview = now < previewUntil;
        if ((!call && !preview) || busy || mc.level == null) return;
        long interval = preview ? 90 : 1000L / Math.max(2, PhoneConfig.get().videoFps);
        if (now - lastCap < interval) return;
        lastCap = now;
        busy = true;
        try {
            Screenshot.takeScreenshot(mc.getMainRenderTarget(), img -> {
                try {
                    int w = img.getWidth(), h = img.getHeight();
                    int cw = Math.min(w, h * FW / FH), x0 = (w - cw) / 2;
                    boolean swap = PhoneConfig.get().swapRedBlue;
                    int[] out = new int[FW * FH];
                    for (int fy = 0; fy < FH; fy++) {
                        int sy = Math.min(h - 1, fy * h / FH + h / (2 * FH));
                        for (int fx = 0; fx < FW; fx++) {
                            int sx = Math.min(w - 1, x0 + fx * cw / FW + cw / (2 * FW));
                            int p = img.getPixel(sx, sy);
                            int r = (p >> 16) & 255, gg = (p >> 8) & 255, b = p & 255;
                            out[fy * FW + fx] = swap ? (b << 16 | gg << 8 | r) : (r << 16 | gg << 8 | b);
                        }
                    }
                    latest = out;
                    latestAt = System.currentTimeMillis();
                    CallVideo.onLocalFrame(out);
                } catch (Throwable t) {
                    // ignore a bad frame
                } finally {
                    img.close();
                    busy = false;
                }
            });
        } catch (Throwable t) {
            busy = false;
        }
    }
}
