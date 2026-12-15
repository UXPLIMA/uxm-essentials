package com.uxplima.uxmessentials.vanish.application.port;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.vanish.application.VanishSync;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public interface NetworkVanishStore {

    long UNKNOWN_RUN = 0L;

    long UNKNOWN_SEQUENCE = 0L;

    boolean apply(String origin, long run, long sequence, VanishSync change);

    void depart(String origin, long run, long sequence, UUID player);

    void heartbeat(String origin, long run, boolean newRun);

    Optional<VanishLevel> levelOf(UUID who);

    Optional<String> nameOf(UUID who);

    Map<UUID, VanishLevel> levels();

    void clear();

    static NetworkVanishStore empty() {
        return Empty.INSTANCE;
    }

    enum Empty implements NetworkVanishStore {
        INSTANCE;

        @Override
        public boolean apply(String origin, long run, long sequence, VanishSync change) {
            return true;
        }

        @Override
        public void depart(String origin, long run, long sequence, UUID player) {}

        @Override
        public void heartbeat(String origin, long run, boolean newRun) {}

        @Override
        public Optional<VanishLevel> levelOf(UUID who) {
            return Optional.empty();
        }

        @Override
        public Optional<String> nameOf(UUID who) {
            return Optional.empty();
        }

        @Override
        public Map<UUID, VanishLevel> levels() {
            return Map.of();
        }

        @Override
        public void clear() {}
    }
}
