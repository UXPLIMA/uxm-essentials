package com.uxplima.uxmessentials.vote.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;

public final class VoteLinks {

    private final List<String> links;
    private final Notifier notifier;

    public VoteLinks(List<String> links, Notifier notifier) {
        this.links = List.copyOf(Objects.requireNonNull(links, "links"));
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void show(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        if (links.isEmpty()) {
            notifier.send(viewer, VoteMessageKey.VOTE_LINKS_EMPTY);
            return;
        }
        notifier.send(viewer, VoteMessageKey.VOTE_LINKS_HEADER);
        for (String link : links) {
            notifier.send(viewer, VoteMessageKey.VOTE_LINKS_ENTRY, Map.of("link", link));
        }
    }

    public List<String> links() {
        return links;
    }
}
