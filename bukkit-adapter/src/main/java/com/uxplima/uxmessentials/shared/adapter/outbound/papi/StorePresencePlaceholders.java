package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StorePresencePlaceholders implements PresencePlaceholders {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final PresenceStore store;
    private final Clock clock;

    public StorePresencePlaceholders(PresenceStore store, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<Snapshot> snapshot(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        PlayerPresence presence = store.current(who);
        Duration afkFor = presence.afk() ? afkDuration(presence.lastActivity()) : Duration.ZERO;
        return Optional.of(
                new Snapshot(presence.afk(), afkFor, presence.afkReason(), presence.vanished(), nickname(who)));
    }

    private Duration afkDuration(Instant since) {
        Duration elapsed = Duration.between(since, clock.instant());
        return elapsed.isNegative() ? Duration.ZERO : elapsed;
    }

    private static String nickname(PlayerRef who) {
        Player player = Bukkit.getPlayer(who.uuid());
        return player == null ? who.name() : PLAIN.serialize(player.displayName());
    }
}
