package dev.strengthphone.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/** Procedurally drawn app icons (no texture assets needed). Base size 40x40. */
public final class Icons {
    private Icons() {}

    /** Draws an icon with the user's chosen icon style applied. */
    public static void drawStyled(GuiGraphics g, String id, int x, int y, int size) {
        draw(g, id, x, y, size);
        int style = dev.strengthphone.client.PhoneConfig.get().iconStyle;
        if (style == 0) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        float s = size / 40f;
        g.pose().scale(s, s);
        if (style == 1) {                                  // shadow: purple/black tint
            Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0x667B2FF7, 0xAA000000);
        } else {                                           // glass: gloss band + rim
            Gfx.rrect(g, 2, 2, 36, 15, 8, 0x30FFFFFF);
            g.fill(6, 39, 34, 40, 0x40FFFFFF);
        }
        g.pose().popMatrix();
    }

    public static void draw(GuiGraphics g, String id, int x, int y, int size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        float s = size / 40f;
        g.pose().scale(s, s);
        final int WHITE = 0xFFFFFFFF;
        switch (id) {
            case "contacts" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFFB5B9C2, 0xFF80848E);
                Gfx.circle(g, 20, 15, 6, WHITE);
                Gfx.rrect(g, 9, 24, 22, 13, 6, WHITE);
            }
            case "facetime" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFF5BE17A, 0xFF1FA83D);
                Gfx.rrect(g, 6, 13, 18, 14, 3, WHITE);
                for (int i = 0; i < 9; i++) {
                    int hh = (int) (3 + i * 0.5);
                    g.fill(25 + i, 20 - hh, 26 + i, 20 + hh, WHITE);
                }
            }
            case "clock" -> {
                Gfx.rrect(g, 0, 0, 40, 40, 10, 0xFF111113);
                Gfx.circle(g, 20, 20, 16, WHITE);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    Gfx.line(g, (int) (20 + 12 * Math.sin(a)), (int) (20 - 12 * Math.cos(a)),
                            (int) (20 + 14 * Math.sin(a)), (int) (20 - 14 * Math.cos(a)), 0xFF444444, 1);
                }
                Gfx.line(g, 20, 20, 20, 10, 0xFF111111, 2);
                Gfx.line(g, 20, 20, 27, 23, 0xFF111111, 2);
                Gfx.circle(g, 20, 20, 1, 0xFFFF9F0A);
            }
            case "camera" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFFD6D8DD, 0xFF8E9098);
                Gfx.rrect(g, 6, 13, 28, 19, 4, 0xFF2C2C2E);
                Gfx.rrect(g, 14, 10, 12, 5, 2, 0xFF2C2C2E);
                Gfx.circle(g, 20, 22, 7, 0xFF0E0E10);
                Gfx.circle(g, 20, 22, 5, 0xFF3A4C7A);
                Gfx.circle(g, 18, 20, 1, WHITE);
                g.fill(28, 15, 31, 17, 0xFFFFD60A);
            }
            case "library" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFF6FB4FF, 0xFF2B5FD9);
                Gfx.rrect(g, 7, 7, 12, 12, 3, 0xFFFF6B6B);
                Gfx.rrect(g, 21, 7, 12, 12, 3, 0xFF5BE17A);
                Gfx.rrect(g, 7, 21, 12, 12, 3, 0xFFFFD60A);
                Gfx.rrect(g, 21, 21, 12, 12, 3, WHITE);
            }
            case "store" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFF2EC5FF, 0xFF1B5BFF);
                Gfx.line(g, 13, 31, 20, 9, WHITE, 3);
                Gfx.line(g, 27, 31, 20, 9, WHITE, 3);
                Gfx.line(g, 15, 25, 25, 25, WHITE, 3);
            }
            case "pixelpaddle" -> {
                Gfx.rrect(g, 0, 0, 40, 40, 10, 0xFF0B0B14);
                for (int i = 4; i < 36; i += 6) g.fill(i, 19, i + 3, 21, 0xFF333344);
                Gfx.rrect(g, 11, 7, 18, 4, 2, 0xFF4FE0FF);
                Gfx.rrect(g, 13, 30, 18, 4, 2, 0xFFFF6B9D);
                g.fill(22, 16, 26, 20, WHITE);
            }
            case "shipwrecked" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFF47B2F0, 0xFF0B4F8A);
                g.fill(19, 9, 21, 25, 0xFF3A2A20);
                for (int sy = 10; sy < 23; sy++) g.fill(21, sy, 21 + (int) ((sy - 9) * 0.9), sy + 1, WHITE);
                Gfx.rrect(g, 8, 24, 24, 7, 3, 0xFF6B4426);
                for (int i = 0; i < 4; i++) g.fill(4 + i * 9, 33, 9 + i * 9, 34, 0x88FFFFFF);
            }
            case "railrunners" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFFFFAA4D, 0xFFDC4A1C);
                Gfx.line(g, 17, 5, 8, 36, 0xFF3A1A10, 2);
                Gfx.line(g, 23, 5, 32, 36, 0xFF3A1A10, 2);
                for (int i = 0; i < 4; i++) {
                    int yy = 11 + i * 7, w = 4 + i * 3;
                    g.fill(20 - w, yy, 20 + w, yy + 1, 0xFF5A2A18);
                }
                Gfx.circle(g, 20, 27, 3, WHITE);
            }
            case "settings" -> {
                Gfx.rrectGrad(g, 0, 0, 40, 40, 10, 0xFF8E8E98, 0xFF4A4A52);
                Gfx.circle(g, 20, 20, 12, 0xFFD8D8DE);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    Gfx.circle(g, (int) (20 + 13 * Math.sin(a)), (int) (20 - 13 * Math.cos(a)), 3, 0xFFD8D8DE);
                }
                Gfx.circle(g, 20, 20, 6, 0xFF4A4A52);
            }
            default -> Gfx.rrect(g, 0, 0, 40, 40, 10, 0xFF888888);
        }
        g.pose().popMatrix();
    }
}
