package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RequestVisibility {

    RequestVisibility EVERYONE = new RequestVisibility() {
        @Override
        public int seeLevel(PlayerRef viewer) {
            return 0;
        }

        @Override
        public boolean hides(PlayerRef target, PlayerRef viewer, int viewerSeeLevel) {
            return false;
        }

        @Override
        public boolean hiddenElsewhere(PlayerRef target, int viewerSeeLevel) {
            return false;
        }
    };

    int SEES_EVERYONE = Integer.MAX_VALUE;

    int seeLevel(PlayerRef viewer);

    boolean hides(PlayerRef target, PlayerRef viewer, int viewerSeeLevel);

    boolean hiddenElsewhere(PlayerRef target, int viewerSeeLevel);
}
