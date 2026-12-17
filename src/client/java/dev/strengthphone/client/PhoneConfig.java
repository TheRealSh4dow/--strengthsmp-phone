package dev.strengthphone.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Persistent phone state, stored in config/strengthphone.json. */
public final class PhoneConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PhoneConfig inst;

    public List<String> installed = new ArrayList<>();      // non-core apps installed from the App Store
    public List<String> favorites = new ArrayList<>();
    public List<String> customContacts = new ArrayList<>();
    public float battery = 87f;
    public int wallpaper = 0;                               // preset index, or -1 for the custom gradient
    public String customTop = "#3B1470", customBottom = "#000000";
    public int iconStyle = 0;                               // 0 default, 1 shadow (purple tint), 2 glass
    public int lockSeconds = 30;                            // auto-lock after being hidden this long (0 = never)
    public boolean notifyMentions = true;
    public int heldSize = 1;                                // 0 small, 1 medium, 2 large
    public int videoFps = 5;                                // FaceTime video frames per second (2-8)
    public boolean swapRedBlue = false;                     // flip if camera colours look wrong on your GPU/driver
    public List<String> notes = new ArrayList<>();
    public List<String> waypoints = new ArrayList<>();      // "name|x|y|z|dimension"
    public String offhandItem = "";                         // e.g. "minecraft:clock"; empty = phone can always be held
    public boolean use24h = true;
    public String messageCommand = "msg";                   // used for Messages + FaceTime fallback ping
    public boolean chatPingFallback = true;
    public Map<String, Integer> highScores = new HashMap<>();

    public static PhoneConfig get() {
        if (inst == null) load();
        return inst;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("strengthphone.json");
    }

    public static void load() {
        try {
            if (Files.exists(path())) inst = GSON.fromJson(Files.readString(path()), PhoneConfig.class);
        } catch (Exception ignored) {
        }
        if (inst == null) inst = new PhoneConfig();
        if (inst.installed == null) inst.installed = new ArrayList<>();
        if (inst.favorites == null) inst.favorites = new ArrayList<>();
        if (inst.customContacts == null) inst.customContacts = new ArrayList<>();
        if (inst.notes == null) inst.notes = new ArrayList<>();
        if (inst.waypoints == null) inst.waypoints = new ArrayList<>();
        if (inst.highScores == null) inst.highScores = new HashMap<>();
        if (inst.messageCommand == null || !inst.messageCommand.matches("[A-Za-z0-9_:]{1,24}")) inst.messageCommand = "msg";
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(get()));
        } catch (Exception ignored) {
        }
    }

    /** Returns true if this is a new best. */
    public boolean best(String game, int score) {
        int old = highScores.getOrDefault(game, 0);
        if (score > old) {
            highScores.put(game, score);
            return true;
        }
        return false;
    }

    public int bestOf(String game) {
        return highScores.getOrDefault(game, 0);
    }

    /** ~1% per 80 s of phone use. */
    public void drain(float seconds) {
        battery = Math.max(1f, battery - seconds / 80f);
    }

    /** Phone "charges" while closed: ~1% per 25 s. */
    public void charge(float seconds) {
        battery = Math.min(100f, battery + seconds / 25f);
    }
}
