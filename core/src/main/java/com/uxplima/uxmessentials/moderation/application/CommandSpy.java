package com.uxplima.uxmessentials.moderation.application;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.CommandSpyStore;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CommandSpy {

    private final CommandSpyStore store;
    private final Notifier notifier;

    public CommandSpy(CommandSpyStore store, Notifier notifier) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean toggle(PlayerRef staff) {
        Objects.requireNonNull(staff, "staff");
        boolean spyingNow = store.toggle(staff);
        notifier.send(staff, spyingNow ? ModerationMessageKey.COMMANDSPY_ON : ModerationMessageKey.COMMANDSPY_OFF);
        return spyingNow;
    }
}
