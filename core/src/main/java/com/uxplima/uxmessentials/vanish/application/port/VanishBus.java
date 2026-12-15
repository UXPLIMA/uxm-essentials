package com.uxplima.uxmessentials.vanish.application.port;

import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.VanishSync;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public interface VanishBus {

    void publish(VanishSync change);

    void publishDeparture(PlayerRef who, VanishLevel level);

    void subscribe(Listener listener);

    boolean healthy();

    interface Listener {

        void changed(String origin, long run, long sequence, VanishSync change);

        void departed(String origin, long run, long sequence, UUID player);

        void pinged(String origin, long run, PeerRun kind);
    }

    enum PeerRun {
        FIRST_HEARD,
        SAME_RUN,
        NEW_RUN
    }

    static VanishBus disabled() {
        return Disabled.INSTANCE;
    }

    enum Disabled implements VanishBus {
        INSTANCE;

        @Override
        public void publish(VanishSync change) {}

        @Override
        public void publishDeparture(PlayerRef who, VanishLevel level) {}

        @Override
        public void subscribe(Listener listener) {}

        @Override
        public boolean healthy() {
            return false;
        }
    }
}
