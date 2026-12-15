package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record IpBanChanged(String originServer, String ip) implements NetworkMessage {

    public IpBanChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(ip, "ip");
        if (ip.isBlank()) {
            throw new IllegalArgumentException("banned ip must not be blank");
        }
    }

    @Override
    public MessageType type() {
        return MessageType.IP_BAN_CHANGED;
    }
}
