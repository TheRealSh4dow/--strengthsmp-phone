package dev.strengthphone.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.strengthphone.net.PhoneSignal;
import dev.strengthphone.client.app.ClockApp;
import dev.strengthphone.client.ui.HeldPhone;
import dev.strengthphone.client.ui.PhoneScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class StrengthPhoneClient implements ClientModInitializer {
    public static KeyMapping OPEN_KEY, HOLD_KEY, UP, DOWN, LEFT, RIGHT, SELECT, BACK;

    private static KeyMapping reg(String name, int key, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.strengthphone." + name, InputConstants.Type.KEYSYM, key, cat));
    }

    @Override
    public void onInitializeClient() {
        PhoneConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("strengthphone", "phone"));
        OPEN_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.strengthphone.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        HOLD_KEY = reg("hold", GLFW.GLFW_KEY_H, category);
        UP = reg("up", GLFW.GLFW_KEY_UP, category);
        DOWN = reg("down", GLFW.GLFW_KEY_DOWN, category);
        LEFT = reg("left", GLFW.GLFW_KEY_LEFT, category);
        RIGHT = reg("right", GLFW.GLFW_KEY_RIGHT, category);
        SELECT = reg("select", GLFW.GLFW_KEY_ENTER, category);
        BACK = reg("back", GLFW.GLFW_KEY_BACKSPACE, category);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (HOLD_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) HeldPhone.toggle();
            }
            HeldPhone.tick(mc);
            while (OPEN_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new PhoneScreen());
            }
            if (!(mc.screen instanceof PhoneScreen) && !HeldPhone.active()) PhoneConfig.get().charge(1f / 20f);
            CallState.tick(mc);
            ClockApp.backgroundTick(mc);
            CameraJob.tick(mc);
        });

        ClientPlayNetworking.registerGlobalReceiver(PhoneSignal.TYPE, (payload, context) -> CallState.onSignal(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            CallState.reset();
            PhoneConfig.save();
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("strengthphone", "call_banner"),
                (GuiGraphics g, net.minecraft.client.DeltaTracker tick) -> { HeldPhone.render(g); CallHud.render(g); });
    }
}
