package com.uxplima.uxmessentials.discord;

public interface DiscordGateway {

    void connect(String token) throws DiscordConnectException;

    void sendToChannel(String channelId, String message);

    boolean isConnected();

    void shutdown();
}
