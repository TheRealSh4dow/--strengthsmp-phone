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
