package com.uxplima.uxmessentials.warps.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;

public final class SetWarpServer {

    private static final Pattern SERVER_NAME = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private final WarpRepository repository;
    private final Notifier notifier;
    private final NetworkPresence presence;
    private final Runnable announce;
    private final Logger log;
    private final Optional<String> recordedServer;
    private final String defaultServerName;

    public SetWarpServer(
            WarpRepository repository,
            Notifier notifier,
            NetworkPresence presence,
            Runnable announce,
            Logger log,
            Optional<String> recordedServer,
            String defaultServerName) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.announce = Objects.requireNonNull(announce, "announce");
        this.log = Objects.requireNonNull(log, "log");
        this.recordedServer = Objects.requireNonNull(recordedServer, "recordedServer");
        this.defaultServerName = Objects.requireNonNull(defaultServerName, "defaultServerName");
    }

    public Result<Unit, WarpError> setHere(PlayerRef actor, WarpName name) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        if (recordedServer.isEmpty()) {
            notifier.send(actor, WarpsMessageKey.WARP_SERVER_UNRECORDED, Map.of());
            return Result.err(WarpError.INVALID_SERVER);
        }
        return set(actor, name, recordedServer.get());
    }

    public Result<Integer, WarpError> setAllHere(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        if (recordedServer.isEmpty()) {
            notifier.send(actor, WarpsMessageKey.WARP_SERVER_UNRECORDED, Map.of());
            return Result.err(WarpError.INVALID_SERVER);
        }
        return setAll(actor, recordedServer.get());
    }

    public Result<Unit, WarpError> set(PlayerRef actor, WarpName name, String server) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        if (!accepted(actor, server)) {
            return Result.err(WarpError.INVALID_SERVER);
        }
        Optional<Warp> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, WarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(WarpError.NOT_FOUND);
        }
        repository.save(existing.get().onServer(server));
        announce.run();
        log.info(
                "event=warp_server_rename actor={} warp={} from={} to={} moved=1",
                actor.uuid(),
                name.value(),
                existing.get().server().orElse(Warp.UNSCOPED),
                server);
        notifier.send(actor, WarpsMessageKey.WARP_SERVER_SET, Map.of("warp", name.value(), "server", server));
        return Result.ok();
    }

    public Result<Integer, WarpError> setAll(PlayerRef actor, String server) {
        Objects.requireNonNull(actor, "actor");
        if (!accepted(actor, server)) {
            return Result.err(WarpError.INVALID_SERVER);
        }
        List<Warp> all = repository.all();
        for (Warp warp : all) {
            repository.save(warp.onServer(server));
        }
        announce.run();
        log.info("event=warp_server_rename actor={} warp=* to={} moved={}", actor.uuid(), server, all.size());
        notifier.send(
                actor,
                WarpsMessageKey.WARP_SERVER_SET_ALL,
                Map.of("count", Integer.toString(all.size()), "server", server));
        return Result.ok(all.size());
    }

    private boolean accepted(PlayerRef actor, String server) {
        Objects.requireNonNull(server, "server");
        if (!SERVER_NAME.matcher(server).matches()) {
            notifier.send(actor, WarpError.INVALID_SERVER.messageKey(), Map.of("server", server));
            return false;
        }
        if (server.equals(defaultServerName)) {
            notifier.send(actor, WarpsMessageKey.WARP_SERVER_DEFAULT, Map.of("server", server));
            return false;
        }
        if (!server.equals(Warp.UNSCOPED) && !presence.isLive(server)) {
            notifier.send(actor, WarpsMessageKey.WARP_SERVER_NOT_RUNNING, Map.of("server", server));
        }
        return true;
    }
}
