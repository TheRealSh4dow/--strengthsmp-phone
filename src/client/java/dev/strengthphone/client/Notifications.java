package dev.strengthphone.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** Phone notifications (shown in the notification center, on the lock screen and as a short banner). */
public final class Notifications {
    public static final class Note {
        public final String appId, title, text;
        public final long time;

        Note(String appId, String title, String text) {
            this.appId = appId;
            this.title = title;
            this.text = text;
            this.time = System.currentTimeMillis();
        }
    }

    public static final List<Note> LIST = new ArrayList<>();
    public static Note toast;
    public static long toastAt;

    private Notifications() {}

    public static void post(String appId, String title, String text) {
        Note n = new Note(appId, title, text);
        LIST.add(0, n);
        while (LIST.size() > 40) LIST.remove(LIST.size() - 1);
        toast = n;
        toastAt = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.7f)));
    }

    public static boolean toastActive() {
        return toast != null && System.currentTimeMillis() - toastAt < 4000;
    }

    public static String ago(long t) {
        long s = (System.currentTimeMillis() - t) / 1000;
        if (s < 60) return "now";
        if (s < 3600) return (s / 60) + "m ago";
        return (s / 3600) + "h ago";
    }
}
