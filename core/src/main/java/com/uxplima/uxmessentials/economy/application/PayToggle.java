package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.PayPreferences;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class PayToggle {

    private final PayPreferences preferences;
    private final EconomyNotifier notifier;

    public PayToggle(PayPreferences preferences, EconomyNotifier notifier) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        boolean accepting = preferences.toggle(who);
        notifier.send(who, accepting ? EconomyMessageKey.PAY_TOGGLE_ON : EconomyMessageKey.PAY_TOGGLE_OFF);
        return accepting;
    }
}
