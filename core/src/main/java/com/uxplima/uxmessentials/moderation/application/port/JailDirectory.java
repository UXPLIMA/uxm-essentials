package com.uxplima.uxmessentials.moderation.application.port;

public interface JailDirectory {

    boolean exists(String jail);

    boolean isWallClock(String jail);

    java.util.List<String> names();

    default java.util.List<String> peekNames() {
        return names();
    }
}
