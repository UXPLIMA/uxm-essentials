package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RegionsPlaceholders {

    boolean available();

    Optional<Standing> standingIn(PlayerRef who);

    int coveringCount(PlayerRef who);

    int worldCount(PlayerRef who);

    default Optional<String> role(PlayerRef who) {
        return Optional.empty();
    }

    default Optional<Boolean> allowed(PlayerRef who, String action) {
        return Optional.empty();
    }

    record Standing(String id, int priority, List<String> owners, List<String> members) {

        public Standing {
            owners = List.copyOf(owners);
            members = List.copyOf(members);
        }
    }
}
