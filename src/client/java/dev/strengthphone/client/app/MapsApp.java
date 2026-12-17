package dev.strengthphone.client.app;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Maps: your coordinates, compass, biome, and saved waypoints with a live arrow and distance. */
public class MapsApp extends App {
    private final TextField name = new TextField();
    private int tracking = -1;
    private float scroll;

    public MapsApp(PhoneUI p) {
        super(p);
        name.max = 16;
    }

    @Override public boolean lightStatus() { return true; }
    @Override public boolean wantsText() { return name.focused; }

    private static String dim() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return "?";
        String s = mc.level.dimension().toString();
        int i = s.lastIndexOf("/ ");
        return i >= 0 ? s.substring(i + 2).replace("]", "").trim() : s;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(0, 0, W, H, 0xFF0F1A14);
        Gfx.text(g, "Maps", 14, 30, 0xFFFFFFFF, 1.6f, false);
        if (mc.player == null || mc.level == null) {
            Gfx.textC(g, "Join a world to use Maps", W / 2f, 200, 0xFF8EA898, 0.9f, false);
            return;
        }
        BlockPos p = mc.player.blockPosition();
        float yaw = mc.player.getYRot();
        String biome = "?";
        try { biome = mc.level.getBiome(p).getRegisteredName().replace("minecraft:", ""); } catch (Throwable ignored) { }
        // compass dial
        int cx = 52, cy = 96;
        Gfx.circle(g, cx, cy, 34, 0xFF2A3D32);
        Gfx.circle(g, cx, cy, 32, 0xFF0F1A14);
        double r = Math.toRadians(-yaw);
        String[] card = {"N", "E", "S", "W"};
        for (int i = 0; i < 4; i++) {
            double a = r + i * Math.PI / 2;
            Gfx.textC(g, card[i], (float) (cx + 24 * Math.sin(a)), (float) (cy - 24 * Math.cos(a)) - 4, i == 0 ? 0xFFFF5A4A : 0xFFFFFFFF, 0.8f, false);
        }
        Gfx.line(g, cx, cy + 8, cx, cy - 10, 0xFF8EE08E, 2);
        Gfx.line(g, cx, cy - 12, cx - 4, cy - 6, 0xFF8EE08E, 2);
        Gfx.line(g, cx, cy - 12, cx + 4, cy - 6, 0xFF8EE08E, 2);
        Gfx.text(g, "X " + p.getX(), 100, 66, 0xFFFFFFFF, 0.95f, false);
        Gfx.text(g, "Y " + p.getY(), 100, 79, 0xFFFFFFFF, 0.95f, false);
        Gfx.text(g, "Z " + p.getZ(), 100, 92, 0xFFFFFFFF, 0.95f, false);
        Gfx.text(g, clip(biome, 90), 100, 108, 0xFF8EE08E, 0.7f, false);
        Gfx.text(g, dim(), 100, 119, 0xFF8EA898, 0.7f, false);

        // tracked waypoint
        List<String> wps = PhoneConfig.get().waypoints;
        if (tracking >= 0 && tracking < wps.size()) {
            String[] w = wps.get(tracking).split("\\|");
            if (w.length >= 5 && w[4].equals(dim())) {
                double dx = Double.parseDouble(w[1]) + 0.5 - mc.player.getX(), dz = Double.parseDouble(w[3]) + 0.5 - mc.player.getZ();
                double rel = Math.atan2(-dx, dz) - Math.toRadians(yaw);
                int ax = 150, ay = 160;
                Gfx.circle(g, ax, ay, 26, 0xFF1C2E24);
                int tx = (int) (ax + 20 * Math.sin(rel)), ty = (int) (ay - 20 * Math.cos(rel));
                Gfx.line(g, ax, ay, tx, ty, 0xFFFFD60A, 3);
                Gfx.circle(g, tx, ty, 3, 0xFFFFD60A);
                Gfx.text(g, w[0], 14, 140, 0xFFFFD60A, 0.9f, false);
                Gfx.text(g, (int) Math.sqrt(dx * dx + dz * dz) + " blocks away", 14, 153, 0xFFFFFFFF, 0.8f, false);
                Gfx.text(g, "Following arrow", 14, 165, 0xFF8EA898, 0.65f, false);
            }
        } else Gfx.text(g, "Tap a waypoint to follow it", 14, 150, 0xFF8EA898, 0.75f, false);

        name.draw(g, 10, 190, 124, 18, "Waypoint name", 0xFF1C2E24, 0xFFFFFFFF, 0xFF8EA898);
        Gfx.button(g, 140, 190, 50, 18, "Save here", 0xFF2E7D4A, 0xFFFFFFFF, Gfx.in(mx, my, 140, 190, 50, 18));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, wps.size() * 30 - 170)));
        for (int i = 0; i < wps.size(); i++) {
            int y = 216 + i * 30 - (int) scroll;
            if (y < 214 || y > H - 54) continue;
            String[] w = wps.get(i).split("\\|");
            if (w.length < 5) continue;
            boolean sel = i == tracking;
            Gfx.rrect(g, 10, y, W - 20, 26, 8, sel ? 0xFF2E5A3E : 0xFF1C2E24);
            Gfx.text(g, w[0], 18, y + 4, 0xFFFFFFFF, 0.85f, false);
            double dist = w[4].equals(dim()) ? Math.sqrt(Math.pow(Double.parseDouble(w[1]) - p.getX(), 2) + Math.pow(Double.parseDouble(w[3]) - p.getZ(), 2)) : -1;
            Gfx.text(g, w[1] + ", " + w[2] + ", " + w[3] + (dist >= 0 ? "   " + (int) dist + "m" : "   other dimension"), 18, y + 15, 0xFF8EA898, 0.6f, false);
            Gfx.textR(g, "x", W - 18, y + 8, 0xFFFF6B6B, 1.0f);
        }
        g.fill(0, H - 54, W, H, 0xFF0F1A14);
    }

    private static String clip(String s, float w) {
        while (s.length() > 1 && Gfx.textW(s, 0.7f) > w) s = s.substring(0, s.length() - 1);
        return s;
    }

    @Override
    public boolean click(int mx, int my, int b) {
        Minecraft mc = Minecraft.getInstance();
        name.focused = Gfx.in(mx, my, 10, 190, 124, 18);
        List<String> wps = PhoneConfig.get().waypoints;
        if (Gfx.in(mx, my, 140, 190, 50, 18) && mc.player != null) {
            String n = name.text.isBlank() ? "Waypoint " + (wps.size() + 1) : name.text.replace("|", "");
            BlockPos p = mc.player.blockPosition();
            wps.add(n + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ() + "|" + dim());
            name.text = "";
            PhoneConfig.save();
        } else if (my >= 214 && my < H - 54) {
            for (int i = 0; i < wps.size(); i++) {
                int y = 216 + i * 30 - (int) scroll;
                if (Gfx.in(mx, my, 10, y, W - 20, 26)) {
                    if (mx > W - 30) {
                        wps.remove(i);
                        if (tracking == i) tracking = -1; else if (tracking > i) tracking--;
                        PhoneConfig.save();
                    } else tracking = i;
                    break;
                }
            }
        }
        return true;
    }

    @Override public void scroll(float a) { scroll -= a * 24; }
    @Override public void typed(char c) { name.type(c); }
    @Override public void key(int key, boolean down) { if (down) name.key(key); }
    @Override public boolean back() { if (name.focused) { name.focused = false; return true; } return false; }
}
