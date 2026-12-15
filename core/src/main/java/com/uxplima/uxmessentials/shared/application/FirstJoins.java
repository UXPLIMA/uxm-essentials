package com.uxplima.uxmessentials.shared.application;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.KnownAccounts;
import com.uxplima.uxmessentials.shared.application.port.Logger;

public final class FirstJoins {

    private final KnownAccounts accounts;
    private final Logger log;
    private final ConcurrentHashMap<UUID, Boolean> knownAtLogin = new ConcurrentHashMap<>();

    public FirstJoins(KnownAccounts accounts, Logger log) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void loggingIn(UUID player) {
        Objects.requireNonNull(player, "player");
        boolean known;
        try {
            known = accounts.known(player);
        } catch (RuntimeException unreachable) {
            log.warn(
                    "event=first_join_unread player={} reason={}; the player counts as known",
                    player,
                    String.valueOf(unreachable.getMessage()));
            known = true;
        }
        knownAtLogin.put(player, known);
    }

    public boolean firstJoin(UUID player, boolean playedHere) {
        Objects.requireNonNull(player, "player");
        if (playedHere) {
            return false;
        }
        Boolean known = knownAtLogin.get(player);
        return known == null || !known;
    }

    public void forget(UUID player) {
        knownAtLogin.remove(Objects.requireNonNull(player, "player"));
    }
}
