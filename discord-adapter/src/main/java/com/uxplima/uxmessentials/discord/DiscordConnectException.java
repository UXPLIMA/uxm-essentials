package com.uxplima.uxmessentials.discord;

public final class DiscordConnectException extends Exception {

    public DiscordConnectException(String message, Throwable cause) {
        super(message, cause);
    }

    public DiscordConnectException(String message) {
        super(message);
    }
}
