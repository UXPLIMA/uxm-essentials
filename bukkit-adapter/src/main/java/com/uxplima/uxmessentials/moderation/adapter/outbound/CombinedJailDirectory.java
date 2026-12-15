package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.moderation.application.port.JailDirectory;
import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CombinedJailDirectory implements JailDirectory {

    private final JailDirectory config;
    private final JailLocationStore store;

    public CombinedJailDirectory(JailDirectory config, JailLocationStore store) {
        this.config = Objects.requireNonNull(config, "config");
        this.store = Objects.requireNonNull(store, "store");
    }

    @Override
    public boolean exists(String jail) {
        Objects.requireNonNull(jail, "jail");
        return config.exists(jail) || store.exists(StoredJail.normalise(jail));
    }

    @Override
    public boolean isWallClock(String jail) {
        Objects.requireNonNull(jail, "jail");
        return config.isWallClock(jail);
    }

    @Override
    public List<String> names() {
        Set<String> union = new LinkedHashSet<>(config.names());
        union.addAll(store.names());
        return union.stream().sorted().toList();
    }

    @Override
    public List<String> peekNames() {
        return config.peekNames();
    }
}
