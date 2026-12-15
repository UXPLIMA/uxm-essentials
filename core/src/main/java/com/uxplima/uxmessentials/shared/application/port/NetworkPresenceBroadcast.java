package com.uxplima.uxmessentials.shared.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.application.networkpresence.RosterMember;
import com.uxplima.uxmessentials.shared.application.networkpresence.RosterStamp;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public interface NetworkPresenceBroadcast {

    NetworkPresenceBroadcast NONE = new NetworkPresenceBroadcast() {
        @Override
        public void joined(RosterStamp stamp, PlayerRef player, PresenceTraits traits) {}

        @Override
        public void left(RosterStamp stamp, PlayerRef player) {}

        @Override
        public void roster(RosterStamp stamp, boolean replyRequested, List<RosterMember> players) {}
    };

    void joined(RosterStamp stamp, PlayerRef player, PresenceTraits traits);

    void left(RosterStamp stamp, PlayerRef player);

    void roster(RosterStamp stamp, boolean replyRequested, List<RosterMember> players);
}
