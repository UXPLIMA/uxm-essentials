package com.uxplima.uxmessentials.moderation.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SeenVisibility {

    int SEES_EVERYONE = Integer.MAX_VALUE;

    SeenVisibility ALWAYS_VISIBLE = new SeenVisibility() {
        @Override
        public int seeLevel(PlayerRef viewer) {
            return SEES_EVERYONE;
        }

        @Override
        public boolean isHiddenHere(PlayerRef viewer, int viewerSeeLevel, PlayerRef target) {
            return false;
        }

        @Override
        public boolean isHiddenElsewhere(int viewerSeeLevel, PlayerRef target) {
            return false;
        }
    };

    int seeLevel(PlayerRef viewer);

    boolean isHiddenHere(PlayerRef viewer, int viewerSeeLevel, PlayerRef target);

    boolean isHiddenElsewhere(int viewerSeeLevel, PlayerRef target);
}
