package com.uxplima.uxmessentials.moderation.application.port;

import java.util.Collection;
import java.util.function.Function;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public interface Sanctions {

    void kick(PlayerRef target, MessageKey reasonKey, String reasonText);

    void kickAddress(String ip, Predicate<PlayerRef> kickable, Function<PlayerRef, String> reasonFor);

    Collection<PlayerRef> onlinePlayers();

    void freeze(PlayerRef target);

    void unfreeze(PlayerRef target);

    boolean isFrozen(PlayerRef target);

    void sendToJail(PlayerRef target, String jail);

    void releaseFromJail(PlayerRef target);
}
