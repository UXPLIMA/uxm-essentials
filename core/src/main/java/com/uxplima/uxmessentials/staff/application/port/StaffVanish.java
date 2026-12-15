package com.uxplima.uxmessentials.staff.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StaffVanish {

    StaffVanish NONE = new StaffVanish() {
        @Override
        public void setVanished(PlayerRef who, boolean vanished) {}

        @Override
        public boolean isVanished(PlayerRef who) {
            return false;
        }
    };

    void setVanished(PlayerRef who, boolean vanished);

    default boolean isVanished(PlayerRef who) {
        return false;
    }
}
