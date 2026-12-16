package dev.strengthphone.client.ui;

import dev.strengthphone.client.PhoneConfig;

public final class Wallpapers {
    public static final String[] NAMES = {"Purple Night", "Shadow", "Violet Haze", "Ember", "Midnight", "Ocean", "Forest", "Crimson"};
    public static final int[][] COLORS = {
            {0xFF3B1470, 0xFF000000}, {0xFF1B0A2E, 0xFF05050A}, {0xFF7B2FF7, 0xFF1A0B3A}, {0xFF5A0F2E, 0xFF000000},
            {0xFF0A0A12, 0xFF2E2E5E}, {0xFF0F2027, 0xFF2C9DC9}, {0xFF0B3D2E, 0xFF6BA368}, {0xFF3A0A0A, 0xFFE03A3A}};

    private Wallpapers() {}

    public static int parse(String hex, int fallback) {
        try {
            String h = hex.startsWith("#") ? hex.substring(1) : hex;
            if (h.length() != 6) return fallback;
            return 0xFF000000 | Integer.parseInt(h, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int top() {
        PhoneConfig c = PhoneConfig.get();
        return c.wallpaper < 0 ? parse(c.customTop, COLORS[0][0]) : COLORS[c.wallpaper % COLORS.length][0];
    }

    public static int bottom() {
        PhoneConfig c = PhoneConfig.get();
        return c.wallpaper < 0 ? parse(c.customBottom, COLORS[0][1]) : COLORS[c.wallpaper % COLORS.length][1];
    }
}
