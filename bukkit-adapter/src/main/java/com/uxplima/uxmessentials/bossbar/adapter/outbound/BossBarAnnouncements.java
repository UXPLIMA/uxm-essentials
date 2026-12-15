package com.uxplima.uxmessentials.bossbar.adapter.outbound;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.bossbar.domain.BossBarWindow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BossBarAnnouncements {

    private final Map<String, BossBarWindow> everybody = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, BossBarWindow>> personal = new ConcurrentHashMap<>();

    public void announce(String id, Duration length, Instant now) {
        everybody.put(Objects.requireNonNull(id, "id"), window(length, now));
    }

    public void send(UUID player, String id, Duration length, Instant now) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        BossBarWindow window = window(length, now);
        personal.compute(player, (who, current) -> {
            Map<String, BossBarWindow> next = new HashMap<>(current == null ? Map.of() : current);
            next.put(id, window);
            return Map.copyOf(next);
        });
    }

    public Optional<BossBarWindow> windowFor(UUID player, String id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        BossBarWindow own = personal.getOrDefault(player, Map.of()).get(id);
        return Optional.ofNullable(own != null ? own : everybody.get(id));
    }

    public void forget(UUID player) {
        personal.remove(Objects.requireNonNull(player, "player"));
    }

    private static BossBarWindow window(Duration length, Instant now) {
        Objects.requireNonNull(length, "length");
        Objects.requireNonNull(now, "now");
        if (length.isNegative() || length.isZero()) {
            throw new IllegalArgumentException("an announcement must last some time");
        }
        return new BossBarWindow(Optional.of(now), now.plus(length));
    }
}
