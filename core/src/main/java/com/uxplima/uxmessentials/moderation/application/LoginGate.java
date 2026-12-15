package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class LoginGate {

    public static final Duration HELD_FOR = Duration.ofSeconds(30);

    private record Held(LoginEnforcement.Standing standing, Instant readAt) {}

    private final LoginEnforcement enforcement;
    private final StorageLane lane;
    private final Notifier notifier;
    private final Logger log;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Held> held = new ConcurrentHashMap<>();

    public LoginGate(LoginEnforcement enforcement, StorageLane lane, Notifier notifier, Logger log, Clock clock) {
        this.enforcement = Objects.requireNonNull(enforcement, "enforcement");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Optional<String> preLogin(PlayerRef who, String ip) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(ip, "ip");
        held.remove(who.uuid());
        LoginEnforcement.Standing standing;
        try {
            standing = enforcement.read(who, ip);
        } catch (RuntimeException failure) {
            log.warn(
                    "event=login_check_failed player={} reason={}; the login was refused so a banned player cannot"
                            + " slip in while storage is unreachable",
                    who.name(),
                    failure.toString());
            return Optional.of(unchecked(who));
        }
        Instant now = clock.instant();
        held.values().removeIf(entry -> expired(entry, now));
        held.put(who.uuid(), new Held(standing, now));
        return Optional.empty();
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        held.remove(player);
    }

    public LoginEnforcement.Decision login(PlayerRef who, String ip, boolean hasBypass, boolean exempt) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(ip, "ip");
        Held entry = held.remove(who.uuid());
        if (entry == null
                || expired(entry, clock.instant())
                || !entry.standing().ip().equals(ip)) {
            log.warn(
                    "event=login_unchecked player={} reason={}; the login was refused and the player asked to join"
                            + " again",
                    who.name(),
                    entry == null ? "no pre-login read" : "stale pre-login read");
            return LoginEnforcement.Decision.retryLater(unchecked(who));
        }
        LoginEnforcement.Standing standing = entry.standing();
        LoginEnforcement.Decision decision = enforcement.decide(standing, hasBypass, exempt);
        lane.background(who, () -> {
            enforcement.record(standing, !decision.allowed());
            if (decision.allowed()) {
                enforcement.carryOver(standing);
            }
        });
        return decision;
    }

    private String unchecked(PlayerRef who) {
        return notifier.render(who, ModerationMessageKey.MOD_LOGIN_UNCHECKED, Map.of());
    }

    private static boolean expired(Held entry, Instant now) {
        return entry.readAt().plus(HELD_FOR).isBefore(now);
    }
}
