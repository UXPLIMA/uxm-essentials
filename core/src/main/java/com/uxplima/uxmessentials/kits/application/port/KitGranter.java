package com.uxplima.uxmessentials.kits.application.port;

import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface KitGranter {

    default boolean preGrant(PlayerRef recipient, KitDefinition kit) {
        return true;
    }

    default boolean hasRoomFor(PlayerRef recipient, KitDefinition kit) {
        return true;
    }

    Grant grant(PlayerRef recipient, KitDefinition kit);

    record Grant(boolean fitInInventory) {

        public static Grant complete() {
            return new Grant(true);
        }

        public static Grant overflowed() {
            return new Grant(false);
        }
    }
}
