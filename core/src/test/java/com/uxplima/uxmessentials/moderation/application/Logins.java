package com.uxplima.uxmessentials.moderation.application;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

final class Logins {

    private Logins() {}

    static LoginEnforcement.Decision check(
            LoginEnforcement login, PlayerRef who, String ip, boolean hasBypass, boolean exempt) {
        LoginEnforcement.Standing standing = login.read(who, ip);
        LoginEnforcement.Decision decision = login.decide(standing, hasBypass, exempt);
        login.record(standing, !decision.allowed());
        if (decision.allowed()) {
            login.carryOver(standing);
        }
        return decision;
    }
}
