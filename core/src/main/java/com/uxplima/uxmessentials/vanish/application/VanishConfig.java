package com.uxplima.uxmessentials.vanish.application;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public record VanishConfig(
        boolean enabled,
        boolean silentChests,
        boolean pickupItems,
        boolean nightVision,
        boolean allowFlight,
        boolean noHunger,
        boolean noDamage,
        boolean mobTarget,
        boolean fakeJoinQuit,
        boolean actionBar,
        boolean joinVanished,
        String fakeQuitMessage,
        String fakeJoinMessage,
        String fakeQuitMessageStaff,
        String fakeJoinMessageStaff,
        boolean crossServer,
        boolean readForeignVanish,
        int foreignVanishLevel,
        Duration hopWindow,
        Duration loadTimeout) {

    private static final String DEFAULT_FAKE_QUIT = "@vanish.fake-quit";
    private static final String DEFAULT_FAKE_JOIN = "@vanish.fake-join";

    private static final String SHIPPED_FAKE_QUIT = "<yellow>{player} left the game";
    private static final String SHIPPED_FAKE_JOIN = "<yellow>{player} joined the game";
    private static final int DEFAULT_HOP_WINDOW_SECONDS = 30;
    private static final int DEFAULT_LOAD_TIMEOUT_SECONDS = 2;

    public VanishConfig {
        Objects.requireNonNull(fakeQuitMessage, "fakeQuitMessage");
        Objects.requireNonNull(fakeJoinMessage, "fakeJoinMessage");
        Objects.requireNonNull(fakeQuitMessageStaff, "fakeQuitMessageStaff");
        Objects.requireNonNull(fakeJoinMessageStaff, "fakeJoinMessageStaff");
        Objects.requireNonNull(hopWindow, "hopWindow");
        Objects.requireNonNull(loadTimeout, "loadTimeout");
    }

    public static VanishConfig from(ConfigStore config, Logger log) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        String quit = config.getString("fake-quit-message", DEFAULT_FAKE_QUIT);
        String join = config.getString("fake-join-message", DEFAULT_FAKE_JOIN);
        if (quit.equals(SHIPPED_FAKE_QUIT) || join.equals(SHIPPED_FAKE_JOIN)) {
            log.info("modules/vanish/config.conf still holds the shipped English fake join or quit line; reading"
                    + " @vanish.fake-quit and @vanish.fake-join from the message files instead, in each viewer's"
                    + " language. Write your own line there to keep one of your own.");
        }
        return new VanishConfig(
                config.getBoolean("enabled", true),
                config.getBoolean("silent-chests", true),
                config.getBoolean("pickup-items", false),
                config.getBoolean("night-vision", true),
                config.getBoolean("allow-flight", true),
                config.getBoolean("no-hunger", true),
                config.getBoolean("no-damage", true),
                config.getBoolean("mob-target", true),
                config.getBoolean("fake-join-quit", true),
                config.getBoolean("action-bar", true),
                config.getBoolean("join-vanished", true),
                current(quit, SHIPPED_FAKE_QUIT, DEFAULT_FAKE_QUIT),
                current(join, SHIPPED_FAKE_JOIN, DEFAULT_FAKE_JOIN),
                config.getString("fake-quit-message-staff", ""),
                config.getString("fake-join-message-staff", ""),
                config.getBoolean("cross-server", false),
                config.getBoolean("foreign.read-supervanish", true),
                config.getInt("foreign.level", VanishLevel.MIN_LEVEL),
                Duration.ofSeconds(Math.max(1, config.getInt("hop-window-seconds", DEFAULT_HOP_WINDOW_SECONDS))),
                Duration.ofSeconds(Math.max(1, config.getInt("load-timeout-seconds", DEFAULT_LOAD_TIMEOUT_SECONDS))));
    }

    private static String current(String read, String shipped, String now) {
        return read.equals(shipped) ? now : read;
    }
}
