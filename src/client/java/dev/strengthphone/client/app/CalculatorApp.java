package dev.strengthphone.client.app;

import dev.strengthphone.client.ui.*;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

public class CalculatorApp extends App {
    private static final String[][] KEYS = {
            {"C", "+/-", "%", "/"}, {"7", "8", "9", "x"}, {"4", "5", "6", "-"}, {"1", "2", "3", "+"}, {"0", ".", "<", "="}};
    private String display = "0";
    private double acc;
    private String op;
    private boolean fresh = true;

    public CalculatorApp(PhoneUI p) {
        super(p);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fill(0, 0, W, H, 0xFF0C0814);
        float sc = display.length() > 9 ? 1.8f : display.length() > 7 ? 2.3f : 3f;
        Gfx.textR(g, display, W - 16, 96, 0xFFFFFFFF, sc);
        if (op != null) Gfx.textR(g, fmt(acc) + " " + op, W - 16, 70, 0xFF9A90B8, 0.9f);
        for (int r = 0; r < 5; r++) for (int c = 0; c < 4; c++) {
            int x = 8 + c * 48, y = 140 + r * 52;
            String k = KEYS[r][c];
            boolean opKey = c == 3, top = r == 0 && c < 3;
            int base = opKey ? (k.equals(op) ? 0xFFFFFFFF : 0xFF8B3DFF) : top ? 0xFF4A3A6A : 0xFF241440;
            boolean hv = Gfx.in(mx, my, x, y, 44, 48);
            Gfx.circle(g, x + 22, y + 24, 22, hv ? Gfx.lerp(base, 0xFFFFFFFF, 0.2f) : base);
            Gfx.textC(g, k, x + 22, y + 17, opKey && k.equals(op) ? 0xFF8B3DFF : 0xFFFFFFFF, 1.5f, false);
        }
    }

    private static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "Error";
        if (v == Math.rint(v) && Math.abs(v) < 1e12) return String.valueOf((long) v);
        String s = String.format("%.8f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.length() > 12 ? String.format("%.6g", v) : s;
    }

    private double val() {
        try { return Double.parseDouble(display); } catch (NumberFormatException e) { return 0; }
    }

    private void compute() {
        if (op == null) return;
        double b = val(), r = switch (op) {
            case "+" -> acc + b;
            case "-" -> acc - b;
            case "x" -> acc * b;
            default -> b == 0 ? Double.NaN : acc / b;
        };
        display = fmt(r);
        acc = r;
    }

    private void press(String k) {
        if (display.equals("Error") && !k.equals("C")) return;
        switch (k) {
            case "C" -> { display = "0"; acc = 0; op = null; fresh = true; }
            case "+/-" -> display = display.startsWith("-") ? display.substring(1) : display.equals("0") ? display : "-" + display;
            case "%" -> display = fmt(val() / 100);
            case "<" -> { if (!fresh && display.length() > 1) display = display.substring(0, display.length() - 1); else if (!fresh) display = "0"; }
            case "+", "-", "x", "/" -> {
                if (op != null && !fresh) compute(); else acc = val();
                op = k;
                fresh = true;
            }
            case "=" -> { compute(); op = null; fresh = true; }
            case "." -> { if (fresh) { display = "0."; fresh = false; } else if (!display.contains(".")) display += "."; }
            default -> {
                if (fresh || display.equals("0")) display = k; else if (display.length() < 14) display += k;
                fresh = false;
            }
        }
    }

    @Override
    public boolean click(int mx, int my, int b) {
        for (int r = 0; r < 5; r++) for (int c = 0; c < 4; c++)
            if (Gfx.in(mx, my, 8 + c * 48, 140 + r * 52, 44, 48)) press(KEYS[r][c]);
        return true;
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) press(String.valueOf(key - GLFW.GLFW_KEY_0));
        else if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) press(String.valueOf(key - GLFW.GLFW_KEY_KP_0));
        else switch (key) {
            case GLFW.GLFW_KEY_KP_ADD -> press("+");
            case GLFW.GLFW_KEY_KP_SUBTRACT, GLFW.GLFW_KEY_MINUS -> press("-");
            case GLFW.GLFW_KEY_KP_MULTIPLY -> press("x");
            case GLFW.GLFW_KEY_KP_DIVIDE, GLFW.GLFW_KEY_SLASH -> press("/");
            case GLFW.GLFW_KEY_PERIOD, GLFW.GLFW_KEY_KP_DECIMAL -> press(".");
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_EQUAL -> press("=");
            case GLFW.GLFW_KEY_BACKSPACE -> press("<");
            case GLFW.GLFW_KEY_DELETE -> press("C");
            default -> { }
        }
    }
}
