package dev.strengthphone.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/** Tiny software 3D: a pitched pinhole camera, convex polygon fill (scanlines) and shaded boxes. y is up, z is forward. */
public final class Gfx3D {
    public double x, y, z, pitch, f, cx, cy;
    public int clipTop = 0, clipBottom = App.H;
    private double cosA, sinA;
    private final float[] o = new float[3];
    private final float[] xs = new float[4], ys = new float[4];

    public Gfx3D set(double x, double y, double z, double pitch, double f, double cx, double cy) {
        this.x = x; this.y = y; this.z = z; this.pitch = pitch; this.f = f; this.cx = cx; this.cy = cy;
        cosA = Math.cos(pitch);
        sinA = Math.sin(pitch);
        return this;
    }

    /** Projects into out = {sx, sy, depth}. Returns false if behind the near plane. */
    public boolean project(double wx, double wy, double wz, float[] out) {
        double rx = wx - x, ry = wy - y, rz = wz - z;
        double yc = ry * cosA + rz * sinA, zc = -ry * sinA + rz * cosA;
        if (zc < 0.08) return false;
        out[0] = (float) (cx + f * rx / zc);
        out[1] = (float) (cy - f * yc / zc);
        out[2] = (float) zc;
        return true;
    }

    public float[] p(double wx, double wy, double wz) {
        float[] r = new float[3];
        return project(wx, wy, wz, r) ? r : null;
    }

    public static int shade(int c, float k) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * k)), g = Math.min(255, (int) (((c >> 8) & 255) * k)),
                b = Math.min(255, (int) ((c & 255) * k));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Fills a convex polygon with already-projected points, clipped to the phone screen and clipTop/clipBottom. */
    public void fillPoly(GuiGraphics g, float[] px, float[] py, int n, int color) {
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) { minY = Math.min(minY, py[i]); maxY = Math.max(maxY, py[i]); }
        int y0 = Math.max(clipTop, (int) Math.ceil(minY)), y1 = Math.min(clipBottom - 1, (int) Math.floor(maxY));
        for (int yy = y0; yy <= y1; yy++) {
            float sy = yy + 0.5f, lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float ya = py[i], yb = py[j];
                if ((ya <= sy && yb > sy) || (yb <= sy && ya > sy)) {
                    float xx = px[i] + (sy - ya) / (yb - ya) * (px[j] - px[i]);
                    lo = Math.min(lo, xx);
                    hi = Math.max(hi, xx);
                }
            }
            if (hi < lo) continue;
            int xa = Math.max(0, Math.round(lo)), xb = Math.min(App.W, Math.max(Math.round(lo) + 1, Math.round(hi)));
            if (xb > xa) g.fill(xa, yy, xb, yy + 1, color);
        }
    }

    /** Quad given by four world-space corners (in order around the quad). */
    public boolean quad(GuiGraphics g, double[] a, double[] b, double[] c, double[] d, int color) {
        double[][] v = {a, b, c, d};
        for (int i = 0; i < 4; i++) {
            if (!project(v[i][0], v[i][1], v[i][2], o)) return false;
            xs[i] = o[0];
            ys[i] = o[1];
        }
        fillPoly(g, xs, ys, 4, color);
        return true;
    }

    /** Horizontal rectangle on plane y. */
    public void flat(GuiGraphics g, double x0, double x1, double z0, double z1, double yy, int color) {
        quad(g, new double[]{x0, yy, z0}, new double[]{x1, yy, z0}, new double[]{x1, yy, z1}, new double[]{x0, yy, z1}, color);
    }

    /** Axis-aligned box seen from in front of / above it: draws front, top and the side facing the camera. */
    public void box(GuiGraphics g, double x0, double x1, double y0, double y1, double z0, double z1, int color) {
        boolean leftVisible = x > (x0 + x1) / 2 ? false : true;   // camera left of centre => we see the x0 side
        // side face
        double sx = leftVisible ? x0 : x1;
        quad(g, new double[]{sx, y0, z0}, new double[]{sx, y0, z1}, new double[]{sx, y1, z1}, new double[]{sx, y1, z0}, shade(color, 0.7f));
        // front face (nearest z)
        quad(g, new double[]{x0, y0, z0}, new double[]{x1, y0, z0}, new double[]{x1, y1, z0}, new double[]{x0, y1, z0}, shade(color, 0.9f));
        // top face
        if (y > y1) quad(g, new double[]{x0, y1, z0}, new double[]{x1, y1, z0}, new double[]{x1, y1, z1}, new double[]{x0, y1, z1}, shade(color, 1.2f));
    }

    public void ball(GuiGraphics g, double wx, double wy, double wz, double r, int color) {
        if (!project(wx, wy, wz, o)) return;
        int rad = Math.max(1, Math.round((float) (f * r / o[2])));
        Gfx.circle(g, Math.round(o[0]), Math.round(o[1]), rad, color);
        if (rad > 3) Gfx.circle(g, Math.round(o[0]) - rad / 3, Math.round(o[1]) - rad / 3, Math.max(1, rad / 3), 0x88FFFFFF);
    }

    /** Fraction used for distance fog, 0 near .. 1 far. */
    public static int fog(int c, int fog, float t) {
        return Gfx.lerp(c, fog, Math.max(0f, Math.min(1f, t)));
    }
}
