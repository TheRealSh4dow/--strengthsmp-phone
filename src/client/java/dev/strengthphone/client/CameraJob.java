package dev.strengthphone.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Runs a delayed, HUD-free screenshot after the phone closes. */
public final class CameraJob {
    public static int photos = 0;
    private static int ticks = -1;
    private static boolean hideHud;
    private static boolean prevHide;
    private static CameraType restore;

    private CameraJob() {}

    public static boolean busy() {
        return ticks >= 0;
    }

    public static void start(Minecraft mc, int delayTicks, boolean hideHudWhenShooting, CameraType restoreType) {
        ticks = delayTicks + 5;
        hideHud = hideHudWhenShooting;
        restore = restoreType;
        prevHide = mc.options.hideGui;
        mc.setScreen(null);
    }

    public static void tick(Minecraft mc) {
        if (ticks < 0) return;
        if (mc.player == null) {
            ticks = -1;
            return;
        }
        ticks--;
        if (ticks > 5 && ticks % 20 == 0) {
            mc.gui.setOverlayMessage(Component.literal("Photo in " + (ticks / 20) + "..."), false);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.6f));
        }
        if (ticks == 4 && hideHud) mc.options.hideGui = true;
        if (ticks == 0) {
            Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(),
                    msg -> mc.execute(() -> mc.gui.getChat().addMessage(msg)));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.8f));
            photos++;
            Notifications.post("camera", "Photo saved", "Saved to your screenshots folder");
            mc.options.hideGui = prevHide;
            if (restore != null) mc.options.setCameraType(restore);
            ticks = -1;
        }
    }
}
