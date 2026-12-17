package dev.strengthphone.client.video;

import net.minecraft.client.gui.GuiGraphics;

/** Draws a 64x96 frame scaled into (x, y, w, h) using horizontal colour runs (no texture APIs needed). */
public final class VideoView {
    private VideoView() {}

    public static void draw(GuiGraphics g, int[] f, int x, int y, int w, int h, boolean mirror) {
        if (f == null || f.length < PovCapture.FW * PovCapture.FH) return;
        int FW = PovCapture.FW, FH = PovCapture.FH;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(w / (float) FW, h / (float) FH);
        for (int row = 0; row < FH; row++) {
            int start = 0, cur = f[row * FW] & 0xF8F8F8;
            for (int col = 1; col <= FW; col++) {
                int c = col < FW ? f[row * FW + col] & 0xF8F8F8 : -1;
                if (c != cur) {
                    int x0 = mirror ? FW - col : start, x1 = mirror ? FW - start : col;
                    g.fill(x0, row, x1, row + 1, 0xFF000000 | cur);
                    start = col;
                    cur = c;
                }
            }
        }
        g.pose().popMatrix();
    }
}
