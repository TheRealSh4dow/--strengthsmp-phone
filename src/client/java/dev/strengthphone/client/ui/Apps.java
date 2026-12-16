package dev.strengthphone.client.ui;

import dev.strengthphone.client.PhoneConfig;
import dev.strengthphone.client.app.*;
import dev.strengthphone.client.game.*;

import java.util.List;

public final class Apps {
    private Apps() {}

    public static final List<AppInfo> ALL = List.of(
            new AppInfo("contacts", "Contacts", "Social", true, "Friends and messages", ContactsApp::new),
            new AppInfo("facetime", "FaceTime", "Social", true, "Call players on the server", FaceTimeApp::new),
            new AppInfo("clock", "Clock", "Utilities", true, "Clock, stopwatch and timer", ClockApp::new),
            new AppInfo("camera", "Camera", "Utilities", true, "Selfies and photos", CameraApp::new),
            new AppInfo("library", "App Library", "Utilities", true, "All your apps", LibraryApp::new),
            new AppInfo("store", "App Store", "Utilities", true, "Get new apps", StoreApp::new),
            new AppInfo("settings", "Settings", "Utilities", true, "Wallpaper, lock screen, held phone", SettingsApp::new),
            new AppInfo("pixelpaddle", "Pixel Paddle", "Games", false, "Neon pong. First to 7 wins", PaddleGame::new),
            new AppInfo("shipwrecked", "Ship Wrecked", "Games", false, "Sink the enemy fleet", ShipGame::new),
            new AppInfo("railrunners", "Rail Runners", "Games", false, "Dodge trains, grab coins", RailGame::new));

    public static AppInfo get(String id) {
        for (AppInfo a : ALL) if (a.id().equals(id)) return a;
        return null;
    }

    public static boolean installed(AppInfo a) {
        return a.core() || PhoneConfig.get().installed.contains(a.id());
    }
}
