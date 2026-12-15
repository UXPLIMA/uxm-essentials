package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.messaging.application.port.ConversationStore;
import com.uxplima.uxmessentials.messaging.application.port.ReplyPartnerStore;
import com.uxplima.uxmessentials.messaging.domain.LastConversation;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.settings.HeldPlayerState;
import com.uxplima.uxmessentials.shared.application.settings.HeldSettings;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SharedConversations implements ConversationStore, HeldSettings {

    private final HeldPlayerState<Optional<LastConversation>> latest;

    public SharedConversations(ReplyPartnerStore store, Scheduler scheduler, Logger log, Consumer<UUID> changed) {
        Objects.requireNonNull(store, "store");
        this.latest = new HeldPlayerState<>(
                "reply-partner",
                new HeldPlayerState.Storage<>() {
                    @Override
                    public Optional<LastConversation> read(UUID owner) {
                        return store.load(owner);
                    }

                    @Override
                    public void write(UUID owner, Optional<LastConversation> before, Optional<LastConversation> after) {
                        after.ifPresent(last -> store.save(owner, last));
                    }
                },
                Optional.empty(),
                scheduler,
                log,
                changed);
    }

    @Override
    public void remember(PlayerRef owner, LastConversation conversation) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(conversation, "conversation");
        latest.set(owner.uuid(), Optional.of(conversation));
    }

    @Override
    public Optional<LastConversation> latest(PlayerRef owner) {
        return latest.get(Objects.requireNonNull(owner, "owner").uuid());
    }

    @Override
    public void forget(PlayerRef owner) {
        latest.forget(Objects.requireNonNull(owner, "owner").uuid());
    }

    @Override
    public boolean holds(UUID player) {
        return latest.holds(player);
    }

    @Override
    public void load(UUID player) {
        latest.load(player);
    }

    @Override
    public void forget(UUID player) {
        latest.forget(player);
    }

    @Override
    public void refresh(UUID player) {
        latest.refresh(player);
    }
}
