package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.Objects;

import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.domain.NameCase;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ServerNameCase {

    private ServerNameCase() {}

    public static NameCase of(Server server) {
        Objects.requireNonNull(server, "server");
        if (server.getOnlineMode() || server.getServerConfig().isProxyOnlineMode()) {
            return NameCase.INSENSITIVE;
        }
        return NameCase.SENSITIVE;
    }
}
