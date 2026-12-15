package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishState;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryVanishStore implements VanishStore {

    private final ConcurrentHashMap<UUID, VanishLevel> vanished = new ConcurrentHashMap<>();
    private final Consumer<UUID> changed;

    public InMemoryVanishStore() {
        this(who -> {});
    }

    public InMemoryVanishStore(Consumer<UUID> changed) {
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    @Override
    public boolean isVanished(UUID who) {
        Objects.requireNonNull(who, "who");
        return vanished.containsKey(who);
    }

    @Override
    public void vanish(UUID who, VanishLevel level) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(level, "level");
        vanished.put(who, level);
        changed.accept(who);
    }

    @Override
    public void reveal(UUID who) {
        Objects.requireNonNull(who, "who");
        if (vanished.remove(who) != null) {
            changed.accept(who);
        }
    }

    @Override
    public Optional<VanishLevel> levelOf(UUID who) {
        Objects.requireNonNull(who, "who");
        return Optional.ofNullable(vanished.get(who));
    }

    @Override
    public Set<UUID> vanished() {
        return Set.copyOf(vanished.keySet());
    }

    @Override
    public VanishState snapshot() {
        return new VanishState(vanished);
    }

    public void clear() {
        vanished.clear();
    }
}
