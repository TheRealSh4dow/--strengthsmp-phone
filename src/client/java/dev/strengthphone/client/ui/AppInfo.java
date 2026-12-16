package dev.strengthphone.client.ui;

import java.util.function.Function;

public record AppInfo(String id, String name, String category, boolean core, String tagline,
                      Function<PhoneScreen, App> factory) {
    public App create(PhoneScreen p) {
        return factory.apply(p);
    }
}
