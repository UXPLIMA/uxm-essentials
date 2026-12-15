package com.uxplima.uxmessentials.messaging.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.domain.IgnoreScope;
import com.uxplima.uxmessentials.messaging.domain.MessagingError;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class Ignore {

    private final IgnoreStore ignores;
    private final Notifier notifier;

    public Ignore(IgnoreStore ignores, Notifier notifier) {
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, MessagingError> ignore(PlayerRef owner, PlayerRef target) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        if (owner.equals(target)) {
            notifier.send(owner, MessagingError.IGNORE_SELF.messageKey());
            return Result.err(MessagingError.IGNORE_SELF);
        }
        ignores.ignore(owner, target, IgnoreScope.ALL);
        notifier.send(owner, MessagingMessageKey.IGNORE_ADDED, Map.of("player", target.name()));
        return Result.ok();
    }

    public void unknown(PlayerRef owner, String name) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        notifier.send(owner, SharedMessageKey.COMMAND_UNKNOWN_PLAYER, Map.of("player", name));
    }
}
