package com.uxplima.uxmessentials.servertweaks.domain;

import java.util.Objects;

public enum SignedSource {
    CHAT("CHAT_RESULT"),
    COMMAND("COMMAND_RESULT");

    private final String wireToken;

    SignedSource(String wireToken) {
        this.wireToken = wireToken;
    }

    public String wireToken() {
        return wireToken;
    }

    public static SignedSource fromWire(String token) {
        Objects.requireNonNull(token, "token");
        for (SignedSource source : values()) {
            if (source.wireToken.equals(token)) {
                return source;
            }
        }
        throw new IllegalArgumentException("unknown SignedVelocity source: " + token);
    }
}
