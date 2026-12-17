package dev.strengthphone.client.video;

import dev.strengthphone.client.CallState;
import dev.strengthphone.net.VoiceChunk;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.util.concurrent.ConcurrentLinkedQueue;

/** FaceTime voice: 8 kHz 16-bit mono from your microphone, played through your speakers. Only runs during a call. */
public final class VoiceIO {
    private static final AudioFormat FMT = new AudioFormat(8000f, 16, 1, true, false);
    private static final ConcurrentLinkedQueue<byte[]> OUT = new ConcurrentLinkedQueue<>();
    public static volatile boolean micOk = true, running;
    private static volatile SourceDataLine speaker;

    private VoiceIO() {}

    public static void start() {
        if (running) return;
        running = true;
        micOk = true;
        Thread t = new Thread(VoiceIO::loop, "strengthphone-voice");
        t.setDaemon(true);
        t.start();
    }

    public static void stop() {
        running = false;
    }

    private static void loop() {
        TargetDataLine mic = null;
        try {
            mic = (TargetDataLine) AudioSystem.getLine(new DataLine.Info(TargetDataLine.class, FMT));
            mic.open(FMT, 6400);
            mic.start();
        } catch (Throwable t) {
            micOk = false;
            mic = null;
        }
        try {
            SourceDataLine s = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, FMT));
            s.open(FMT, 16000);
            s.start();
            speaker = s;
        } catch (Throwable t) {
            speaker = null;
        }
        byte[] buf = new byte[1600];                       // 100 ms
        while (running) {
            try {
                if (mic == null) {
                    Thread.sleep(100);
                    continue;
                }
                int n = mic.read(buf, 0, buf.length);
                if (n > 0 && !CallState.micMuted && CallState.phase == CallState.Phase.CONNECTED) {
                    byte[] copy = java.util.Arrays.copyOf(buf, n);
                    if (CallState.testMode) play(copy);          // echo test so you can hear yourself
                    else OUT.add(copy);
                }
            } catch (Throwable t) {
                break;
            }
        }
        if (mic != null) { mic.stop(); mic.close(); }
        SourceDataLine s = speaker;
        speaker = null;
        if (s != null) { s.stop(); s.close(); }
        running = false;
        OUT.clear();
    }

    /** Called from the client tick: send queued microphone chunks (keeps all network sends on the main thread). */
    public static void flush() {
        byte[] b;
        int sent = 0;
        while ((b = OUT.poll()) != null && sent++ < 4) {
            if (CallState.hasCompanion()) ClientPlayNetworking.send(new VoiceChunk(b));
        }
        if (sent >= 4) OUT.clear();
    }

    public static void play(byte[] d) {
        SourceDataLine s = speaker;
        if (s == null || d == null || d.length == 0) return;
        if (s.available() >= d.length) s.write(d, 0, d.length);   // drop instead of blocking
    }
}
