package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record SeenRecord(PlayerRef player, Optional<String> lastIp, Instant firstSeen, Instant lastSeen) {

    public SeenRecord {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lastIp, "lastIp");
        Objects.requireNonNull(firstSeen, "firstSeen");
        Objects.requireNonNull(lastSeen, "lastSeen");
    }

    public static SeenRecord firstJoin(PlayerRef player, Optional<String> ip, Instant at) {
        return new SeenRecord(player, ip, at, at);
    }

    public SeenRecord touched(Instant at, Optional<String> ip) {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(ip, "ip");
        return new SeenRecord(player, ip.or(() -> lastIp), firstSeen, at);
    }
}
