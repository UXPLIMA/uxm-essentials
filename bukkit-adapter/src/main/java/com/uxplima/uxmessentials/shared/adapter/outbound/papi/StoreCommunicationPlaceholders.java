package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.uxplima.uxmessentials.communication.adapter.ChatLock;
import com.uxplima.uxmessentials.communication.application.port.BroadcastOptOutStore;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StoreCommunicationPlaceholders implements CommunicationPlaceholders {

    private final ChatLock chatLock;
    private final BroadcastOptOutStore optOutStore;
    private final Function<UUID, ReaderText.Affix> affixes;
    private final BiFunction<UUID, String, String> lines;

    public StoreCommunicationPlaceholders(
            ChatLock chatLock,
            BroadcastOptOutStore optOutStore,
            Function<UUID, ReaderText.Affix> affixes,
            BiFunction<UUID, String, String> lines) {
        this.chatLock = Objects.requireNonNull(chatLock, "chatLock");
        this.optOutStore = Objects.requireNonNull(optOutStore, "optOutStore");
        this.affixes = Objects.requireNonNull(affixes, "affixes");
        this.lines = Objects.requireNonNull(lines, "lines");
    }

    @Override
    public String prefix(PlayerRef who, PlayerRef reader) {
        return lines.apply(reader.uuid(), affixes.apply(who.uuid()).prefix());
    }

    @Override
    public String suffix(PlayerRef who, PlayerRef reader) {
        return lines.apply(reader.uuid(), affixes.apply(who.uuid()).suffix());
    }

    @Override
    public boolean chatEnabled() {
        return !chatLock.isLocked();
    }

    @Override
    public boolean receivesBroadcasts(PlayerRef who) {
        return optOutStore.receivesBroadcasts(Objects.requireNonNull(who, "who"));
    }
}
