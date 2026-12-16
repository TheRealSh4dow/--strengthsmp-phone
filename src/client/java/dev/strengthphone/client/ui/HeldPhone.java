package dev.strengthphone.client.ui;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.StrengthPhoneClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import org.lwjgl.glfw.GLFW;

/**
 * HELD mode: the phone is drawn in your off-hand corner of the HUD while you keep moving, fighting and looking.
 * Two ways to use it: keys (arrows = pointer, Enter = tap, Backspace = back) or offhand CURSOR MODE (P) which frees
 * the real mouse cursor over the held phone ({@link HeldCursorScreen}).
 */
public final class HeldPhone {
    public static boolean raised;
    private static float slide;
    private static float px = PhoneUI.W / 2f, py = 200;
    private static int heldTicks;
    private static final boolean[] prev = new boolean[5];
    private static long last = System.nanoTime();
    // layout of the last drawn frame (screen coords of the phone origin + scale) for mouse mapping
    private static float lx, ly, lk = 1f;

    private HeldPhone() {}

    public static boolean active() { return raised || slide > 0.01f; }

    public static int logicalX(double sx) { return (int) Math.floor((sx - lx) / lk); }
    public static int logicalY(double sy) { return (int) Math.floor((sy - ly) / lk); }

    /** null when the offhand requirement (if configured) is satisfied. */
    public static String offhandProblem(Minecraft mc) {
        String need = PhoneConfig.get().offhandItem;
        if (need == null || need.isBlank() || mc.player == null) return null;
        String have = BuiltInRegistries.ITEM.getKey(mc.player.getOffhandItem().getItem()).toString();
        return have.equals(need.trim()) ? null : "Hold " + need.trim() + " in your offhand to use the phone";
    }

    public static boolean toggle() {
        Minecraft mc = Minecraft.getInstance();
        if (!raised) {
            String problem = offhandProblem(mc);
            if (problem != null) {
                mc.gui.setOverlayMessage(Component.literal(problem), false);
                return false;
            }
            raised = true;
        } else {
            raised = false;
            PhoneUI.I.closeNow();
            for (int i = 0; i < prev.length; i++) prev[i] = false;
        }
        return raised;
    }

    /** Opens offhand cursor mode (only possible while the phone is held in the offhand). */
    public static void openCursorMode(Minecraft mc) {
        if (!raised) {
            mc.gui.setOverlayMessage(Component.literal("Hold your phone first (press its Hold key)"), false);
            return;
        }
        if (offhandProblem(mc) != null) return;
        mc.setScreen(new HeldCursorScreen());
    }

    public static void tick(Minecraft mc) {
        if (raised && mc.player != null && offhandProblem(mc) != null) {          // item left the offhand
            toggle();
            mc.gui.setOverlayMessage(Component.literal("Phone put away"), false);
            if (mc.screen instanceof HeldCursorScreen) mc.setScreen(null);
            return;
        }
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
            py = Math.max(4, Math.min(PhoneUI.H - 4, py + dy * speed));
            while (StrengthPhoneClient.SELECT.consumeClick()) {
                ui.click((int) px, (int) py, 0);
                ui.release((int) px, (int) py);
            }
        }
        drain(StrengthPhoneClient.UP);
        drain(StrengthPhoneClient.DOWN);
        drain(StrengthPhoneClient.LEFT);
        drain(StrengthPhoneClient.RIGHT);
        if (ui.usesKeys()) drain(StrengthPhoneClient.SELECT);
        while (StrengthPhoneClient.BACK.consumeClick()) {
            if (!ui.back()) toggle();                      // Backspace at the home screen puts the phone away
        }
        while (StrengthPhoneClient.HOME_KEY.consumeClick()) ui.home();
        while (StrengthPhoneClient.NOTIF_KEY.consumeClick()) ui.toggleNotifications();
        while (StrengthPhoneClient.CLOSE_KEY.consumeClick()) toggle();
    }

    private static void drain(KeyMapping m) {
        while (m.consumeClick()) { /* state is read through isDown */ }
    }

    /** HUD render (no screen open). */
    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) { last = System.nanoTime(); return; }
        frame(g, true, -1, -1);
    }

    /** Draws the held phone. With sx >= 0 the real mouse (screen coords) drives hover; otherwise the key pointer does. */
    static void frame(GuiGraphics g, boolean keyPointer, int sx, int sy) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        slide = raised ? Math.min(1f, slide + dt * 4f) : Math.max(0f, slide - dt * 4f);
        if (slide <= 0.001f || mc.player == null) return;

        float e = 1 - (1 - slide) * (1 - slide) * (1 - slide);
        int sw = g.guiWidth(), sh = g.guiHeight();
        float[] mult = {0.8f, 1f, 1.25f};
        float k = Math.min(1.3f, sh * 0.62f * mult[Math.max(0, Math.min(2, PhoneConfig.get().heldSize))] / (PhoneUI.H + 16));
        k = Math.min(k, (sh - 4f) / (PhoneUI.H + 16));
        float phoneW = (PhoneUI.W + 16) * k, phoneH = (PhoneUI.H + 16) * k;

        boolean cursor = !keyPointer;
        double speed = mc.player.getDeltaMovement().horizontalDistance();
        float t = now / 1_000_000_000f;
        float sway = cursor ? 0 : (float) Math.sin(t * 9f) * 1.6f * (float) Math.min(1.0, speed * 4);
        float bob = cursor ? 0 : (float) Math.abs(Math.sin(t * 9f)) * 2.2f * (float) Math.min(1.0, speed * 4);

        boolean leftSide = mc.options.mainHand().get() == HumanoidArm.RIGHT;     // off-hand side
        float x = (leftSide ? 6 + 8 * k : sw - 6 - phoneW + 8 * k) + sway;
        float y = sh - phoneH + 8 * k - 3 + (1 - e) * (phoneH + 10) + bob;
        lx = x;
        ly = y;
        lk = k;

        int mx = keyPointer ? (int) px : logicalX(sx), my = keyPointer ? (int) py : logicalY(sy);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(k, k);
        PhoneUI.I.draw(g, mx, my, true);
        if (keyPointer && !PhoneUI.I.usesKeys() && !PhoneUI.I.isLocked() || keyPointer && PhoneUI.I.isLocked()) {
            Gfx.circle(g, (int) px, (int) py, 6, 0x66FFFFFF);
            Gfx.circle(g, (int) px, (int) py, 3, 0xFFFFFFFF);
        }
        g.pose().popMatrix();

        if (slide > 0.9f) {
            String hint = keyPointer
                    ? (PhoneUI.I.usesKeys() ? "Arrows: play   Backspace: back" : "Arrows: pointer   Enter: tap   Backspace: back")
                    : "Cursor mode: click the phone   [cursor key]: exit";
            int tx = leftSide ? 6 : sw - 6 - mc.font.width(hint);
            g.drawString(mc.font, hint, tx, (int) (sh - phoneH - 10), 0xAAFFFFFF, true);
        }
    }
}
