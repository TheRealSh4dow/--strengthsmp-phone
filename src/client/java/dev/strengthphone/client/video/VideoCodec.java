package dev.strengthphone.client.video;

import java.io.ByteArrayOutputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** RGB565 + deflate. A 64x96 frame is 12 KB raw and usually 3-6 KB compressed. */
public final class VideoCodec {
    private VideoCodec() {}

    public static byte[] pack(int[] rgb) {
        byte[] raw = new byte[rgb.length * 2];
        for (int i = 0; i < rgb.length; i++) {
            int c = rgb[i], r = (c >> 19) & 31, g = (c >> 10) & 63, b = (c >> 3) & 31;
            int v = r << 11 | g << 5 | b;
            raw[i * 2] = (byte) (v >> 8);
            raw[i * 2 + 1] = (byte) v;
        }
        Deflater d = new Deflater(Deflater.BEST_SPEED);
        d.setInput(raw);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(6000);
        byte[] buf = new byte[4096];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return out.toByteArray();
    }

    public static int[] unpack(byte[] data) {
        try {
            Inflater inf = new Inflater();
            inf.setInput(data);
            byte[] raw = new byte[PovCapture.FW * PovCapture.FH * 2];
            int n = 0;
            while (n < raw.length && !inf.finished()) {
                int r = inf.inflate(raw, n, raw.length - n);
                if (r == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                n += r;
            }
            inf.end();
            if (n != raw.length) return null;
            int[] out = new int[PovCapture.FW * PovCapture.FH];
            for (int i = 0; i < out.length; i++) {
                int v = (raw[i * 2] & 255) << 8 | (raw[i * 2 + 1] & 255);
                int r = (v >> 11) & 31, g = (v >> 5) & 63, b = v & 31;
                out[i] = (r << 3 | r >> 2) << 16 | (g << 2 | g >> 4) << 8 | (b << 3 | b >> 2);
            }
            return out;
        } catch (DataFormatException e) {
            return null;
        }
    }
}
