package com.uxplima.uxmessentials.messaging.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.domain.MessagingError;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class Unignore {

    private final IgnoreStore ignores;
    private final Notifier notifier;

    public Unignore(IgnoreStore ignores, Notifier notifier) {
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, MessagingError> unignore(PlayerRef owner, PlayerRef target) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        if (!ignores.load(owner).ignores(target)) {
            notifier.send(owner, MessagingError.NOT_IGNORED.messageKey(), Map.of("player", target.name()));
            return Result.err(MessagingError.NOT_IGNORED);
        }
        ignores.unignore(owner, target);
        notifier.send(owner, MessagingMessageKey.IGNORE_REMOVED, Map.of("player", target.name()));
        return Result.ok();
    }
}
