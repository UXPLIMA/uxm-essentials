package com.uxplima.uxmessentials.messaging.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.SocialSpyStore;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class SocialSpy {

    private final SocialSpyStore socialSpy;
    private final Notifier notifier;

    public SocialSpy(SocialSpyStore socialSpy, Notifier notifier) {
        this.socialSpy = Objects.requireNonNull(socialSpy, "socialSpy");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean toggle(PlayerRef staff) {
        Objects.requireNonNull(staff, "staff");
        if (!socialSpy.ready(staff)) {
            notifier.send(staff, SharedMessageKey.COMMAND_ERROR);
            return socialSpy.isSpying(staff);
        }
        boolean spyingNow = socialSpy.toggle(staff);
        notifier.send(staff, spyingNow ? MessagingMessageKey.SOCIALSPY_ON : MessagingMessageKey.SOCIALSPY_OFF);
        return spyingNow;
    }

    public boolean watch(PlayerRef staff, PlayerRef target) {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(target, "target");
        if (!socialSpy.ready(staff)) {
            notifier.send(staff, SharedMessageKey.COMMAND_ERROR);
            return false;
        }
        boolean watchingNow = socialSpy.toggleTarget(staff, target);
        MessagingMessageKey key =
                watchingNow ? MessagingMessageKey.SOCIALSPY_WATCHING : MessagingMessageKey.SOCIALSPY_UNWATCHED;
        notifier.send(staff, key, Map.of("player", target.name()));
        return watchingNow;
    }
}
