package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishState;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ForeignVanishStore implements VanishStore {

    private static final String SUPER_VANISH = "SuperVanish";
    private static final String PREMIUM_VANISH = "PremiumVanish";
    private static final String API_CLASS = "de.myzelyam.api.vanish.VanishAPI";

    @FunctionalInterface
    public interface ForeignVanish {

        Set<UUID> hidden();
    }

    private final VanishStore delegate;
    private final ForeignVanish foreign;
    private final VanishLevel level;

    public ForeignVanishStore(VanishStore delegate, ForeignVanish foreign, VanishLevel level) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.foreign = Objects.requireNonNull(foreign, "foreign");
        this.level = Objects.requireNonNull(level, "level");
    }

    public static boolean present(Server server) {
        Objects.requireNonNull(server, "server");
        return server.getPluginManager().isPluginEnabled(SUPER_VANISH)
                || server.getPluginManager().isPluginEnabled(PREMIUM_VANISH);
    }

    @Override
    public boolean isVanished(UUID who) {
        Objects.requireNonNull(who, "who");
        return delegate.isVanished(who) || foreign.hidden().contains(who);
    }

    @Override
    public void vanish(UUID who, VanishLevel useLevel) {
        delegate.vanish(who, useLevel);
    }

    @Override
    public void reveal(UUID who) {
        delegate.reveal(who);
    }

    @Override
    public Optional<VanishLevel> levelOf(UUID who) {
        Objects.requireNonNull(who, "who");
        return delegate.levelOf(who).or(() -> foreign.hidden().contains(who) ? Optional.of(level) : Optional.empty());
    }

    @Override
    public Set<UUID> vanished() {
        Set<UUID> hidden = foreign.hidden();
        if (hidden.isEmpty()) {
            return delegate.vanished();
        }
        Set<UUID> merged = new HashSet<>(delegate.vanished());
        merged.addAll(hidden);
        return Set.copyOf(merged);
    }

    @Override
    public VanishState snapshot() {
        VanishState merged = delegate.snapshot();
        for (UUID hidden : foreign.hidden()) {
            if (!merged.isVanished(hidden)) {
                merged = merged.withVanished(hidden, level);
            }
        }
        return merged;
    }

    public static final class ForeignVanishPoll implements ForeignVanish {

        private final Server server;
        private final Logger log;
        private final AtomicBoolean warned = new AtomicBoolean();

        private volatile @Nullable Method isInvisible;
        private volatile Set<UUID> hidden = Set.of();

        public ForeignVanishPoll(Server server, Logger log) {
            this.server = Objects.requireNonNull(server, "server");
            this.log = Objects.requireNonNull(log, "log");
        }

        @Override
        public Set<UUID> hidden() {
            return hidden;
        }

        public void refresh() {
            hidden = read();
        }

        private Set<UUID> read() {
            try {
                Method probe = isInvisible;
                if (probe == null) {
                    probe = Class.forName(API_CLASS).getMethod("isInvisible", Player.class);
                    isInvisible = probe;
                }
                Set<UUID> invisible = new HashSet<>();
                for (Player player : server.getOnlinePlayers()) {
                    if (Boolean.TRUE.equals(probe.invoke(null, player))) {
                        invisible.add(player.getUniqueId());
                    }
                }
                return Set.copyOf(invisible);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException unreadable) {
                if (warned.compareAndSet(false, true)) {
                    log.warn("event=foreign_vanish_read_failed reason={}", unreadable.toString());
                }
                return Set.of();
            }
        }
    }
}
