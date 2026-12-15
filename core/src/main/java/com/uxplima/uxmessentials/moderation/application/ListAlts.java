package com.uxplima.uxmessentials.moderation.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.AltGroup;
import com.uxplima.uxmessentials.shared.domain.IpAssociation;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListAlts {

    private final IpHistoryStore ipHistory;
    private final PlayerLookup players;
    private final Notifier notifier;

    public ListAlts(IpHistoryStore ipHistory, PlayerLookup players, Notifier notifier) {
        this.ipHistory = Objects.requireNonNull(ipHistory, "ipHistory");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void list(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        List<IpAssociation> associations = ipHistory.sharingTokenWith(target.uuid());
        if (associations.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.ALTS_NO_IP, Map.of("player", target.name()));
            return;
        }
        List<UUID> alts = List.copyOf(AltGroup.of(target.uuid(), associations).alts());
        if (alts.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.ALTS_NONE, Map.of("player", target.name()));
            return;
        }
        notifier.send(
                actor,
                ModerationMessageKey.ALTS_HEADER,
                Map.of("player", target.name(), "count", Integer.toString(alts.size())));
        alts.forEach(uuid -> notifier.send(actor, ModerationMessageKey.ALTS_ENTRY, Map.of("alt", name(uuid))));
    }

    private String name(UUID uuid) {
        return players.findByUuid(uuid).map(PlayerRef::name).orElseGet(uuid::toString);
    }
}
