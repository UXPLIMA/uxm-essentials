package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface MessagingPlaceholders {

    long unreadMail(PlayerRef who);

    long totalMail(PlayerRef who);

    Optional<String> replyTarget(PlayerRef who);

    boolean acceptingMessages(PlayerRef who);

    boolean socialSpy(PlayerRef who);

    int ignoringCount(PlayerRef who);

    boolean ignores(PlayerRef owner, PlayerRef other);
}
