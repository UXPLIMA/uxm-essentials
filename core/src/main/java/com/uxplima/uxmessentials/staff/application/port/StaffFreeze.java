package com.uxplima.uxmessentials.staff.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface StaffFreeze {

    StaffFreeze NONE = new StaffFreeze() {
        @Override
        public FreezeOutcome toggle(PlayerRef actor, PlayerRef target) {
            return FreezeOutcome.UNAVAILABLE;
        }

        @Override
        public boolean isFrozen(PlayerRef target) {
            return false;
        }
    };

    FreezeOutcome toggle(PlayerRef actor, PlayerRef target);

    boolean isFrozen(PlayerRef target);

    enum FreezeOutcome {
        FROZEN,
        UNFROZEN,
        EXEMPT,
        UNAVAILABLE
    }
}
