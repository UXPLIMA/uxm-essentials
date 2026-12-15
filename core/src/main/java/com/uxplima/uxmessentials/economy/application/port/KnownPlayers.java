package com.uxplima.uxmessentials.economy.application.port;

public interface KnownPlayers {

    void recordAll();

    static KnownPlayers none() {
        return () -> {};
    }
}
