package com.uxplima.uxmessentials.communication.application;

import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.communication.application.port.BroadcastOptOutStore;
import com.uxplima.uxmessentials.shared.application.settings.PlayerSwitches;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SharedBroadcastOptOut implements BroadcastOptOutStore {

    public static final String BROADCASTS = "broadcasts";

    public static final Set<String> NAMES = Set.of(BROADCASTS);

    private final PlayerSwitches switches;

    public SharedBroadcastOptOut(PlayerSwitches switches) {
        this.switches = Objects.requireNonNull(switches, "switches");
    }

    @Override
    public boolean receivesBroadcasts(PlayerRef who) {
        return switches.isOn(who.uuid(), BROADCASTS, true);
    }

    @Override
    public boolean toggle(PlayerRef who) {
        return !switches.flip(who.uuid(), BROADCASTS, true).orElseGet(() -> receivesBroadcasts(who));
    }

    @Override
    public boolean ready(PlayerRef who) {
        return switches.ready(who.uuid());
    }

    @Override
    public void forget(PlayerRef who) {
        Objects.requireNonNull(who, "who");
    }
}
