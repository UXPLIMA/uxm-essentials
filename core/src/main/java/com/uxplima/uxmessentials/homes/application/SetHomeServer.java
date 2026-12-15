package com.uxplima.uxmessentials.homes.application;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.homes.application.port.HomeServers;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeError;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class SetHomeServer {

    private static final Pattern SERVER_NAME = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private final HomeServers servers;
    private final Notifier notifier;
    private final NetworkPresence presence;
    private final Runnable announce;
    private final Logger log;
    private final String defaultServerName;

    public SetHomeServer(
            HomeServers servers,
            Notifier notifier,
            NetworkPresence presence,
            Runnable announce,
            Logger log,
            String defaultServerName) {
        this.servers = Objects.requireNonNull(servers, "servers");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.announce = Objects.requireNonNull(announce, "announce");
        this.log = Objects.requireNonNull(log, "log");
        this.defaultServerName = Objects.requireNonNull(defaultServerName, "defaultServerName");
    }

    public Result<Integer, HomeError> rename(PlayerRef actor, String from, String to) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        for (String name : new String[] {from, to}) {
            if (!SERVER_NAME.matcher(name).matches()) {
                notifier.send(actor, HomeError.INVALID_SERVER.messageKey(), Map.of("server", name));
                return Result.err(HomeError.INVALID_SERVER);
            }
        }
        if (from.equals(Home.UNSCOPED)) {
            notifier.send(actor, HomesMessageKey.HOME_SERVER_FROM_UNSCOPED, Map.of("server", from));
            return Result.err(HomeError.INVALID_SERVER);
        }
        if (to.equals(defaultServerName)) {
            notifier.send(actor, HomesMessageKey.HOME_SERVER_DEFAULT, Map.of("server", to));
            return Result.err(HomeError.INVALID_SERVER);
        }
        if (!to.equals(Home.UNSCOPED) && !presence.isLive(to)) {
            notifier.send(actor, HomesMessageKey.HOME_SERVER_NOT_RUNNING, Map.of("server", to));
        }
        int moved = from.equals(to) ? 0 : servers.rename(from, to);
        if (moved > 0) {
            announce.run();
        }
        log.info("event=home_server_rename actor={} from={} to={} moved={}", actor.uuid(), from, to, moved);
        notifier.send(
                actor,
                HomesMessageKey.HOME_SERVER_SET,
                Map.of("count", Integer.toString(moved), "from", from, "to", to));
        return Result.ok(moved);
    }
}
