package dev.strengthphone.client.ui;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.StrengthPhoneClient;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** FULL-SCREEN phone mode: big phone in the middle of the screen, mouse + keyboard. The world keeps running. */
public class PhoneScreen extends Screen {
    private static final int W = PhoneUI.W, H = PhoneUI.H;
    private final PhoneUI ui = PhoneUI.I;
    private float open = 0f;
    private long last = System.nanoTime();
    private float k = 1f, cx, cy;

    public PhoneScreen() {
        super(Component.literal("Phone"));
    }

    @Override
    protected void init() {
        ui.closeRequested = false;
        if (dev.strengthphone.client.CallState.phase != dev.strengthphone.client.CallState.Phase.IDLE
                && !(ui.app() instanceof dev.strengthphone.client.app.FaceTimeApp)) ui.launchId("facetime");
    }

    @Override
    public boolean isPauseScreen() {
        return false; // the world keeps running: this is a phone, not a menu
    }

    private static float ease(float t) {
        float u = 1 - Math.max(0, Math.min(1, t));
        return 1 - u * u * u;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        open = Math.min(1f, open + dt * 4.5f);
        float e = ease(open);
        g.fill(0, 0, width, height, ((int) (120 * e)) << 24);
        float s = Math.min(1.5f, (height - 14f) / (H + 14f));
        k = s * (0.9f + 0.1f * e);
        cx = width / 2f;
        cy = height / 2f + (1 - e) * height * 0.3f;

        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(k, k);
        g.pose().translate(-W / 2f, -H / 2f);
        ui.draw(g, lx(mouseX), ly(mouseY), open >= 0.9f);
        g.pose().popMatrix();
        if (ui.closeRequested) onClose();
    }

    private int lx(double mx) { return (int) Math.floor((mx - cx) / k + W / 2.0); }
    private int ly(double my) { return (int) Math.floor((my - cy) / k + H / 2.0); }

    @Override
    public boolean mouseClicked(MouseButtonEvent ev, boolean dbl) {
        if (open >= 0.9f) ui.click(lx(ev.x()), ly(ev.y()), ev.button());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent ev) {
        ui.release(lx(ev.x()), ly(ev.y()));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
        ui.drag(lx(ev.x()), ly(ev.y()));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        ui.scroll((float) sy);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent ev) {
        int key = ev.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (!ui.back()) onClose();
            return true;
        }
        if (!ui.typing() && StrengthPhoneClient.OPEN_KEY != null
                && KeyBindingHelper.getBoundKeyOf(StrengthPhoneClient.OPEN_KEY).getValue() == key) {
            onClose();
            return true;
        }
        if (!ui.typing()) {
            if (StrengthPhoneClient.is(StrengthPhoneClient.CLOSE_KEY, key)) { onClose(); return true; }
            if (StrengthPhoneClient.is(StrengthPhoneClient.HOME_KEY, key)) { ui.home(); return true; }
            if (StrengthPhoneClient.is(StrengthPhoneClient.NOTIF_KEY, key)) { ui.toggleNotifications(); return true; }
        }
        ui.key(key, true);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent ev) {
        ui.key(ev.key(), false);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent ev) {
        ui.typed((char) ev.codepoint());
        return true;
    }

    @Override
    public void removed() {
        if (ui.app() != null && !ui.app().keepAlive()) ui.closeNow();
        PhoneConfig.save();
    }
}
