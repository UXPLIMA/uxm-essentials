package com.uxplima.uxmessentials.teleport.application.port;

import java.util.function.Consumer;

import com.uxplima.uxmessentials.teleport.application.RemoteTeleport;

public interface TeleportNetwork {

    String localServer();

    void send(RemoteTeleport message);

    void subscribe(Consumer<RemoteTeleport> handler);
}
