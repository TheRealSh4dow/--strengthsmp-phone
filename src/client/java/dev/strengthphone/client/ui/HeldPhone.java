package dev.strengthphone.client.ui;

import dev.strengthphone.client.StrengthPhoneClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import org.lwjgl.glfw.GLFW;

/**
 * HELD mode: the phone is drawn in your off-hand corner of the HUD while you keep moving, fighting and looking.
 * It is driven by keys (arrows move a pointer, Enter taps, Backspace = back), so your mouse stays on the camera.
 */
public final class HeldPhone {
    public static boolean raised;
    private static float slide;                 // 0 = lowered, 1 = fully raised
    private static float px = PhoneUI.W / 2f, py = 200;
    private static int heldTicks;
    private static final boolean[] prev = new boolean[5];
    private static long last = System.nanoTime();

    private HeldPhone() {}

    public static boolean active() {
        return raised || slide > 0.01f;
    }

    public static void toggle() {
        raised = !raised;
        if (!raised) {
            PhoneUI.I.closeNow();     // lowering the phone puts the camera app etc. away
            for (int i = 0; i < prev.length; i++) prev[i] = false;
        }
    }

    /** Called every client tick. */
    public static void tick(Minecraft mc) {
        if (!raised || mc.screen != null || mc.player == null) return;
        PhoneUI ui = PhoneUI.I;
        KeyMapping[] dirs = {StrengthPhoneClient.UP, StrengthPhoneClient.DOWN, StrengthPhoneClient.LEFT, StrengthPhoneClient.RIGHT,
                StrengthPhoneClient.SELECT};
        int[] codes = {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_SPACE};

        if (ui.usesKeys()) {                               // games: arrows are the game controls
            for (int i = 0; i < 5; i++) {
                boolean d = dirs[i].isDown();
                if (d != prev[i]) ui.key(codes[i], d);
                prev[i] = d;
            }
            while (StrengthPhoneClient.SELECT.consumeClick()) { /* handled via isDown above */ }
            while (StrengthPhoneClient.UP.consumeClick() | StrengthPhoneClient.DOWN.consumeClick()
                    | StrengthPhoneClient.LEFT.consumeClick() | StrengthPhoneClient.RIGHT.consumeClick()) { }
        } else {                                           // everything else: arrows steer a pointer
            for (int i = 0; i < 5; i++) {
                if (prev[i]) ui.key(codes[i], false);
                prev[i] = false;
            }
            int dx = (dirs[3].isDown() ? 1 : 0) - (dirs[2].isDown() ? 1 : 0);
            int dy = (dirs[1].isDown() ? 1 : 0) - (dirs[0].isDown() ? 1 : 0);
            heldTicks = (dx != 0 || dy != 0) ? heldTicks + 1 : 0;
            float speed = Math.min(14f, 4f + heldTicks * 0.6f);
            px = Math.max(4, Math.min(PhoneUI.W - 4, px + dx * speed));
            py = Math.max(28, Math.min(PhoneUI.H - 4, py + dy * speed));
            while (StrengthPhoneClient.UP.consumeClick() | StrengthPhoneClient.DOWN.consumeClick()
                    | StrengthPhoneClient.LEFT.consumeClick() | StrengthPhoneClient.RIGHT.consumeClick()) { }
            while (StrengthPhoneClient.SELECT.consumeClick()) {
                ui.click((int) px, (int) py, 0);
                ui.release((int) px, (int) py);
            }
        }
        while (StrengthPhoneClient.BACK.consumeClick()) {
            if (!ui.back()) toggle();                      // Backspace at the home screen puts the phone away
        }
    }

    /** HUD render. */
    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        slide = raised ? Math.min(1f, slide + dt * 4f) : Math.max(0f, slide - dt * 4f);
        if (slide <= 0.001f || mc.screen != null || mc.player == null) return;

        float e = 1 - (1 - slide) * (1 - slide) * (1 - slide);
        int sw = g.guiWidth(), sh = g.guiHeight();
        float k = Math.min(1.1f, sh * 0.62f / (PhoneUI.H + 16));
        float phoneW = (PhoneUI.W + 16) * k, phoneH = (PhoneUI.H + 16) * k;

        double speed = mc.player.getDeltaMovement().horizontalDistance();
        float t = (now / 1_000_000_000f);
        float sway = (float) Math.sin(t * 9f) * 1.6f * (float) Math.min(1.0, speed * 4);
        float bob = (float) Math.abs(Math.sin(t * 9f)) * 2.2f * (float) Math.min(1.0, speed * 4);

        boolean leftSide = mc.options.mainHand().get() == HumanoidArm.RIGHT;     // off-hand side
        float x = leftSide ? 6 + 8 * k : sw - 6 - phoneW + 8 * k;
        float y = sh - phoneH + 8 * k - 3 + (1 - e) * (phoneH + 10) + bob;

        g.pose().pushMatrix();
        g.pose().translate(x + sway, y);
        g.pose().scale(k, k);
        PhoneUI.I.draw(g, (int) px, (int) py, true);
        if (!PhoneUI.I.usesKeys()) {                       // pointer
            Gfx.circle(g, (int) px, (int) py, 6, 0x66FFFFFF);
            Gfx.circle(g, (int) px, (int) py, 3, 0xFFFFFFFF);
        }
        g.pose().popMatrix();
        if (slide > 0.9f) {
            String hint = PhoneUI.I.usesKeys() ? "Arrows: play   Backspace: back" : "Arrows: pointer   Enter: tap   Backspace: back";
            int tx = leftSide ? 6 : sw - 6 - mc.font.width(hint);
            g.drawString(mc.font, hint, tx, (int) (sh - phoneH - 10), 0xAAFFFFFF, true);
        }
    }
}
