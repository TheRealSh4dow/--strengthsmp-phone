package dev.strengthphone.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Small in-game banner for incoming / active FaceTime calls while the phone is closed. */
final class CallHud {
    private CallHud() {}

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui) return;
        if (!dev.strengthphone.client.ui.HeldPhone.active() && Notifications.toastActive() && CallState.phase != CallState.Phase.INCOMING) {
            Notifications.Note n = Notifications.toast;
            String text = n.title + ": " + n.text;
            if (text.length() > 60) text = text.substring(0, 60) + "...";
            int tw = mc.font.width(text) + 20, tx = g.guiWidth() - tw - 6;
            g.fill(tx, 30, tx + tw, 46, 0xE01E1033);
            g.fill(tx, 30, tx + 2, 46, 0xFF8B3DFF);
            g.drawString(mc.font, text, tx + 10, 34, 0xFFFFFFFF, false);
        }
        CallState.Phase p = CallState.phase;
        if (p == CallState.Phase.IDLE || p == CallState.Phase.OUTGOING) return;
        String text;
        int bg;
        if (p == CallState.Phase.INCOMING) {
            String key = KeyBindingHelper.getBoundKeyOf(StrengthPhoneClient.OPEN_KEY).getDisplayName().getString();
            text = "FaceTime: " + CallState.peerName + " is calling - press " + key + " to answer";
            bg = (System.currentTimeMillis() / 500) % 2 == 0 ? 0xE0248A3D : 0xE030A14E;
        } else {
            long s = (System.currentTimeMillis() - CallState.since) / 1000;
            text = "FaceTime with " + CallState.peerName + "  " + String.format("%d:%02d", s / 60, s % 60);
            bg = 0xE0248A3D;
        }
        int w = mc.font.width(text) + 20;
        int x = (g.guiWidth() - w) / 2;
        g.fill(x, 6, x + w, 24, bg);
        g.fill(x, 6, x + w, 7, 0x40FFFFFF);
        g.drawString(mc.font, text, x + 10, 11, 0xFFFFFFFF, false);
    }
}
