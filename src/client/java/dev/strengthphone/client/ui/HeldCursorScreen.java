package dev.strengthphone.client.ui;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.StrengthPhoneClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * OFFHAND CURSOR MODE: shows the real mouse cursor so you can click, scroll and type on the held phone.
 * The world keeps running and your movement keys keep working (they are passed straight through),
 * but the mouse is free, so the camera does not turn and clicks go to the phone, not to the world.
 */
public class HeldCursorScreen extends Screen {
    private final PhoneUI ui = PhoneUI.I;

    public HeldCursorScreen() {
        super(Component.literal("Phone cursor"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private KeyMapping[] walkKeys() {
        var o = Minecraft.getInstance().options;
        return new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        HeldPhone.frame(g, false, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent ev, boolean dbl) {
        ui.click(HeldPhone.logicalX(ev.x()), HeldPhone.logicalY(ev.y()), ev.button());
        ui.closeRequested = false;          // clicking beside the phone does nothing in cursor mode
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent ev) {
        ui.release(HeldPhone.logicalX(ev.x()), HeldPhone.logicalY(ev.y()));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
        ui.drag(HeldPhone.logicalX(ev.x()), HeldPhone.logicalY(ev.y()));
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
        if (ui.typing()) {                                           // text fields get every key
            ui.key(key, true);
            return true;
        }
        if (StrengthPhoneClient.is(StrengthPhoneClient.CURSOR_KEY, key)) { onClose(); return true; }
        if (StrengthPhoneClient.is(StrengthPhoneClient.CLOSE_KEY, key)) { HeldPhone.toggle(); onClose(); return true; }
        if (StrengthPhoneClient.is(StrengthPhoneClient.HOME_KEY, key)) { ui.home(); return true; }
        if (StrengthPhoneClient.is(StrengthPhoneClient.NOTIF_KEY, key)) { ui.toggleNotifications(); return true; }
        for (KeyMapping m : walkKeys()) {                           // keep walking while the cursor is free
            if (StrengthPhoneClient.is(m, key)) {
                m.setDown(true);
                return true;
            }
        }
        ui.key(key, true);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent ev) {
        int key = ev.key();
        for (KeyMapping m : walkKeys()) if (StrengthPhoneClient.is(m, key)) m.setDown(false);
        ui.key(key, false);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent ev) {
        ui.typed((char) ev.codepoint());
        return true;
    }

    @Override
    public void removed() {
        for (KeyMapping m : walkKeys()) m.setDown(false);
        PhoneConfig.save();
    }
}
