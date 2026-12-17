package dev.strengthphone.client.app;

import dev.strengthphone.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Piano with note-block instruments, keyboard play (A S D F G H J K L / W E T Y U O P) and record + playback. */
public class PianoApp extends App {
    private static final String[] NAMES = {"Harp", "Bell", "Flute", "Pling", "Guitar", "Bass"};
    private static final int[] WHITE = {0, 2, 4, 5, 7, 9, 11};
    private static final int WK = 14, KX = 9, KY = 170, KW = 13, KH = 150;
    private final List<Holder<SoundEvent>> inst = List.of(SoundEvents.NOTE_BLOCK_HARP, SoundEvents.NOTE_BLOCK_BELL,
            SoundEvents.NOTE_BLOCK_FLUTE, SoundEvents.NOTE_BLOCK_PLING, SoundEvents.NOTE_BLOCK_GUITAR, SoundEvents.NOTE_BLOCK_BASS);
    private int cur;
    private int lit = -1;
    private long litUntil;
    private boolean recording, playing;
    private final List<long[]> rec = new ArrayList<>();     // {semitone, time offset ms}
    private long recStart, playStart;
    private int playIdx;

    public PianoApp(PhoneUI p) {
        super(p);
    }

    private static int whiteSemi(int i) { return (i / 7) * 12 + WHITE[i % 7]; }

    private void play(int semi) {
        float pitch = (float) Math.pow(2, (semi - 12) / 12.0);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(inst.get(cur), pitch));
        lit = semi;
        litUntil = System.currentTimeMillis() + 160;
        if (recording) rec.add(new long[]{semi, System.currentTimeMillis() - recStart});
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        long now = System.currentTimeMillis();
        g.fill(0, 0, W, H, 0xFF120A20);
        Gfx.text(g, "Piano", 14, 30, 0xFFFFFFFF, 1.6f, false);
        for (int i = 0; i < NAMES.length; i++) {
            int x = 10 + (i % 3) * 61, y = 62 + (i / 3) * 20;
            Gfx.button(g, x, y, 57, 16, NAMES[i], cur == i ? 0xFF8B3DFF : 0xFF241440, 0xFFFFFFFF, Gfx.in(mx, my, x, y, 57, 16));
        }
        Gfx.button(g, 10, 108, 57, 16, recording ? "Stop rec" : "Record", recording ? 0xFFB3261E : 0xFF241440, 0xFFFFFFFF, Gfx.in(mx, my, 10, 108, 57, 16));
        Gfx.button(g, 71, 108, 57, 16, playing ? "Stop" : "Play back", playing ? 0xFFB3261E : 0xFF241440, 0xFFFFFFFF, Gfx.in(mx, my, 71, 108, 57, 16));
        Gfx.text(g, rec.size() + " notes", 136, 112, 0xFF9A90B8, 0.7f, false);
        if (playing) {
            while (playIdx < rec.size() && now - playStart >= rec.get(playIdx)[1]) {
                boolean r = recording;
                recording = false;
                play((int) rec.get(playIdx)[0]);
                recording = r;
                playIdx++;
            }
            if (playIdx >= rec.size() && now - playStart > (rec.isEmpty() ? 0 : rec.get(rec.size() - 1)[1]) + 400) playing = false;
        }
        for (int i = 0; i < WK; i++) {
            int s = whiteSemi(i);
            boolean on = lit == s && now < litUntil;
            Gfx.rrect(g, KX + i * KW, KY, KW - 1, KH, 3, on ? 0xFFC9A7FF : 0xFFFFFFFF);
        }
        for (int i = 0; i < WK; i++) {
            int o = i % 7;
            if (o == 2 || o == 6) continue;                      // no black key after E and B
            int s = whiteSemi(i) + 1;
            boolean on = lit == s && now < litUntil;
            Gfx.rrect(g, KX + i * KW + KW - 4, KY, 8, KH * 6 / 10, 2, on ? 0xFF8B3DFF : 0xFF000000);
        }
        Gfx.textC(g, "Keys: A S D F G H J K L   (black: W E T Y U O P)", W / 2f, KY + KH + 12, 0xFF6F6590, 0.6f, false);
    }

    private int hit(int mx, int my) {
        if (my < KY || my >= KY + KH) return -1;
        for (int i = 0; i < WK; i++) {                                   // black keys first (they sit on top)
            int o = i % 7;
            if (o == 2 || o == 6) continue;
            if (Gfx.in(mx, my, KX + i * KW + KW - 4, KY, 8, KH * 6 / 10)) return whiteSemi(i) + 1;
        }
        for (int i = 0; i < WK; i++) if (Gfx.in(mx, my, KX + i * KW, KY, KW - 1, KH)) return whiteSemi(i);
        return -1;
    }

    @Override
    public boolean click(int mx, int my, int b) {
        for (int i = 0; i < NAMES.length; i++) if (Gfx.in(mx, my, 10 + (i % 3) * 61, 62 + (i / 3) * 20, 57, 16)) cur = i;
        if (Gfx.in(mx, my, 10, 108, 57, 16)) {
            recording = !recording;
            if (recording) { rec.clear(); recStart = System.currentTimeMillis(); playing = false; }
        } else if (Gfx.in(mx, my, 71, 108, 57, 16) && !rec.isEmpty()) {
            playing = !playing;
            recording = false;
            playStart = System.currentTimeMillis();
            playIdx = 0;
        }
        int k = hit(mx, my);
        if (k >= 0) play(k);
        return true;
    }

    @Override
    public void key(int key, boolean down) {
        if (!down) return;
        int[] whites = {GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H,
                GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_L};
        for (int i = 0; i < whites.length; i++) if (key == whites[i]) { play(whiteSemi(i)); return; }
        int[] blacks = {GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_E, -1, GLFW.GLFW_KEY_T, GLFW.GLFW_KEY_Y, GLFW.GLFW_KEY_U, -1, GLFW.GLFW_KEY_O, GLFW.GLFW_KEY_P};
        for (int i = 0; i < blacks.length; i++) if (blacks[i] == key) { play(whiteSemi(i) + 1); return; }
    }
}
