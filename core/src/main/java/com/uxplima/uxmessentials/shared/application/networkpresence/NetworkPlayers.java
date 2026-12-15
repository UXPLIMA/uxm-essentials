package com.uxplima.uxmessentials.shared.application.networkpresence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public final class NetworkPlayers {

    public static final int SEES_ALL = Integer.MAX_VALUE;

    private static final Comparator<OnlinePlayer> BY_NAME =
            Comparator.comparing(online -> online.player().name().toLowerCase(Locale.ROOT));

    private final NetworkPresence presence;
    private final Supplier<NameCase> names;

    public NetworkPlayers(NetworkPresence presence, Supplier<NameCase> names) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.names = Objects.requireNonNull(names, "names");
    }

    public List<OnlinePlayer> elsewhere(int seeLevel) {
        List<OnlinePlayer> seen = new ArrayList<>();
        for (OnlinePlayer online : remote()) {
            if (traits(online).visibleTo(seeLevel)) {
                seen.add(online);
            }
        }
        seen.sort(BY_NAME);
        return List.copyOf(seen);
    }

    public List<OnlinePlayer> staffElsewhere(int seeLevel) {
        List<OnlinePlayer> staff = new ArrayList<>();
        for (OnlinePlayer online : elsewhere(seeLevel)) {
            if (traits(online).staff()) {
                staff.add(online);
            }
        }
        return List.copyOf(staff);
    }

    public int staffElsewhereCount() {
        int count = 0;
        for (OnlinePlayer online : remote()) {
            if (traits(online).staff()) {
                count++;
            }
        }
        return count;
    }

    public Optional<OnlinePlayer> findElsewhere(String name, int seeLevel) {
        Objects.requireNonNull(name, "name");
        String wanted = name.strip();
        if (wanted.isEmpty()) {
            return Optional.empty();
        }
        boolean sensitive = names.get() == NameCase.SENSITIVE;
        if (!sensitive
                && presence.findByName(wanted)
                        .filter(online -> online.server().equals(presence.localServer()))
                        .isPresent()) {
            return Optional.empty();
        }
        List<OnlinePlayer> remote = remote();
        for (OnlinePlayer online : remote) {
            if (online.player().name().equals(wanted)) {
                return seen(online, seeLevel);
            }
        }
        if (sensitive) {
            return Optional.empty();
        }
        OnlinePlayer caseless = null;
        for (OnlinePlayer online : remote) {
            if (online.player().name().equalsIgnoreCase(wanted)) {
                if (caseless != null
                        && !caseless.player().uuid().equals(online.player().uuid())) {
                    return Optional.empty();
                }
                caseless = online;
            }
        }
        return caseless == null ? Optional.empty() : seen(caseless, seeLevel);
    }

    private Optional<OnlinePlayer> seen(OnlinePlayer online, int seeLevel) {
        return traits(online).visibleTo(seeLevel) ? Optional.of(online) : Optional.empty();
    }

    private List<OnlinePlayer> remote() {
        String here = presence.localServer();
        List<OnlinePlayer> remote = new ArrayList<>();
        for (OnlinePlayer online : presence.online()) {
            if (!online.server().equals(here)) {
                remote.add(online);
            }
        }
        return remote;
    }

    private PresenceTraits traits(OnlinePlayer online) {
        return presence.traits(online.player().uuid()).orElse(PresenceTraits.UNKNOWN);
    }
}
