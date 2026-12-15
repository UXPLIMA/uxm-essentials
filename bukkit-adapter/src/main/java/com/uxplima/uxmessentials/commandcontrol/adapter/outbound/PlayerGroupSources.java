package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.Objects;

import org.bukkit.Server;

import com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess;
import net.luckperms.api.LuckPermsProvider;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerGroupSources {

    private PlayerGroupSources() {}

    public static PlayerGroupSource create(Server server) {
        Objects.requireNonNull(server, "server");
        if (!LuckPermsAccess.isPresent(server)) {
            return PlayerGroupSource.empty();
        }
        return new LuckPermsPlayerGroupSource(LuckPermsProvider.get());
    }
}
