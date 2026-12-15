package com.uxplima.uxmessentials.shared.adapter.outbound.playerdata;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.PlayerDataRepository;
import com.uxplima.uxmessentials.shared.application.port.PlayerDataStore;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.Nullable;

public final class CachingPlayerDataStore implements PlayerDataStore {

    private final PlayerDataRepository repository;
    private final Scheduler scheduler;
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<String, String>> cache = new ConcurrentHashMap<>();

    public CachingPlayerDataStore(PlayerDataRepository repository, Scheduler scheduler) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        cache.put(player, new ConcurrentHashMap<>(repository.loadAll(player)));
    }

    public void evict(UUID player) {
        Objects.requireNonNull(player, "player");
        cache.remove(player);
    }

    @Override
    public Optional<String> get(UUID player, String key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        ConcurrentHashMap<String, String> map = cache.get(player);
        return map == null ? Optional.empty() : Optional.ofNullable(map.get(key));
    }

    @Override
    public double number(UUID player, String key, double fallback) {
        return parse(get(player, key).orElse(null), fallback);
    }

    @Override
    public void set(UUID player, String key, String value) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        forWrite(player).put(key, value);
        persist(player, key, value);
    }

    @Override
    public double apply(UUID player, String key, NumericOp op, double operand) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(op, "op");
        if (op == NumericOp.DIV && operand == 0.0) {
            return number(player, key, 0.0);
        }
        double[] result = new double[1];
        forWrite(player).compute(key, (k, current) -> {
            double base = parse(current, 0.0);
            double next =
                    switch (op) {
                        case SET -> operand;
                        case ADD -> base + operand;
                        case SUB -> base - operand;
                        case MUL -> base * operand;
                        case DIV -> base / operand;
                    };
            result[0] = next;
            return format(next);
        });
        persist(player, key, format(result[0]));
        return result[0];
    }

    @Override
    public void remove(UUID player, String key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        ConcurrentHashMap<String, String> map = cache.get(player);
        if (map != null) {
            map.remove(key);
        }
        scheduler.async(() -> repository.delete(player, key));
    }

    @Override
    public Map<String, String> all(UUID player) {
        Objects.requireNonNull(player, "player");
        ConcurrentHashMap<String, String> map = cache.get(player);
        return map == null ? Map.of() : Map.copyOf(map);
    }

    private ConcurrentHashMap<String, String> forWrite(UUID player) {
        return cache.computeIfAbsent(player, p -> new ConcurrentHashMap<>());
    }

    private void persist(UUID player, String key, String value) {
        scheduler.async(() -> repository.upsert(player, key, value));
    }

    private static double parse(@Nullable String raw, double fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException notNumeric) {
            return fallback;
        }
    }

    private static String format(double value) {
        if (Double.isFinite(value) && value == Math.floor(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
