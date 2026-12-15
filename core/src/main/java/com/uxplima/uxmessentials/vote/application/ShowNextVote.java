package com.uxplima.uxmessentials.vote.application;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.DurationText;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.SiteCooldown;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.VoteSiteCatalog;
import com.uxplima.uxmessentials.vote.domain.VoteSiteSpec;

public final class ShowNextVote {

    private final VoteRepository repository;
    private final VoteSiteCatalog catalog;
    private final Notifier notifier;

    public ShowNextVote(VoteRepository repository, VoteSiteCatalog catalog, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void show(PlayerRef viewer, Instant now) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(now, "now");

        if (catalog.sites().isEmpty()) {
            notifier.send(viewer, VoteMessageKey.VOTE_NEXT_NONE);
            return;
        }

        notifier.send(viewer, VoteMessageKey.VOTE_NEXT_HEADER);
        for (VoteSiteSpec spec : catalog.sites()) {
            SiteCooldown cd =
                    new SiteCooldown(spec.name(), repository.lastVoteAtSite(viewer, spec.service()), spec.cooldown());
            if (cd.isVotable(now)) {
                notifier.send(viewer, VoteMessageKey.VOTE_NEXT_AVAILABLE, Map.of("site", spec.name()));
            } else {
                notifier.send(
                        viewer,
                        VoteMessageKey.VOTE_NEXT_ENTRY,
                        Map.of("site", spec.name(), "time", DurationText.humanize(cd.remaining(now))));
            }
        }
    }
}
