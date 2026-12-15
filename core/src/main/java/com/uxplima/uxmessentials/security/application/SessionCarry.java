package com.uxplima.uxmessentials.security.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.security.application.port.VerifiedSessions;
import com.uxplima.uxmessentials.security.application.port.VerifiedSessions.Session;

public final class SessionCarry {

    private final VerifiedSessions sessions;
    private final Duration grace;

    public SessionCarry(VerifiedSessions sessions, Duration grace) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.grace = Objects.requireNonNull(grace, "grace");
        if (grace.isNegative()) {
            throw new IllegalArgumentException("grace must not be negative: " + grace);
        }
    }

    public boolean enabled() {
        return !grace.isZero();
    }

    public boolean holds(UUID player) {
        return enabled()
                && sessions.find(Objects.requireNonNull(player, "player")).isPresent();
    }

    public void proved(UUID player, String server, Optional<UUID> connection, Optional<String> ipHash, Instant now) {
        if (enabled()) {
            sessions.record(player, server, connection, ipHash, now);
        }
    }

    public boolean carries(
            UUID player,
            String server,
            Arrival arrival,
            Optional<String> ipHash,
            Instant now,
            Predicate<String> stillOn) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(arrival, "arrival");
        Objects.requireNonNull(ipHash, "ipHash");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(stillOn, "stillOn");
        if (!enabled()) {
            return false;
        }
        Optional<Session> found = sessions.find(player);
        if (found.isEmpty() || !matches(found.get(), server, arrival, ipHash, now, stillOn)) {
            return false;
        }
        return sessions.take(player, server, found.get(), now);
    }

    public void left(UUID player, String server, Instant now) {
        if (enabled()) {
            sessions.release(player, server, now.plus(grace));
        }
    }

    public void started(String server, Instant now) {
        sessions.releaseAll(server, now);
    }

    public boolean proxySeen() {
        return sessions.proxySeen();
    }

    public void proxyHeard(Instant now) {
        sessions.markProxySeen(now);
    }

    public void forgetProxy() {
        sessions.forgetProxySeen();
    }

    public void revoke(UUID player) {
        sessions.revoke(player);
    }

    private static boolean matches(
            Session session,
            String server,
            Arrival arrival,
            Optional<String> ipHash,
            Instant now,
            Predicate<String> stillOn) {
        if (session.expiresAt().isPresent() && !now.isBefore(session.expiresAt().get())) {
            return false;
        }
        return switch (arrival) {
            case Arrival.ProxySwitch confirmed ->
                session.connection().isPresent() && session.connection().get().equals(confirmed.connection());
            case Arrival.ProxyLogin login -> false;
            case Arrival.Unconfirmed unconfirmed -> false;
            case Arrival.NoProxy none ->
                session.connection().isEmpty()
                        && ipHash.isPresent()
                        && session.ipHash().equals(ipHash)
                        && (session.expiresAt().isPresent() || stillElsewhere(session.heldBy(), server, stillOn));
        };
    }

    private static boolean stillElsewhere(String heldBy, String server, Predicate<String> stillOn) {
        return !heldBy.equals(server) && stillOn.test(heldBy);
    }

    public sealed interface Arrival {

        record ProxySwitch(UUID connection) implements Arrival {

            public ProxySwitch {
                Objects.requireNonNull(connection, "connection");
            }
        }

        record ProxyLogin() implements Arrival {}

        record Unconfirmed() implements Arrival {}

        record NoProxy() implements Arrival {}
    }
}
