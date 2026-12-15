package com.uxplima.uxmessentials.ranks.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.ranks.application.port.PendingRankActions;
import com.uxplima.uxmessentials.ranks.application.port.RankActionRunner;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class RankActions {

    private final RankActionRunner runner;
    private final PendingRankActions pending;
    private final Scheduler scheduler;
    private final Logger log;

    public RankActions(RankActionRunner runner, PendingRankActions pending, Scheduler scheduler, Logger log) {
        this.runner = Objects.requireNonNull(runner, "runner");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void deliver(PlayerRef who, List<String> lines, boolean present) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(lines, "lines");
        if (lines.isEmpty()) {
            return;
        }
        if (present && runHere(who, lines)) {
            return;
        }
        keep(who, lines);
    }

    public void joined(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        scheduler.async(() -> {
            List<String> lines;
            try {
                lines = pending.take(who.uuid());
            } catch (RuntimeException failure) {
                log.error("failed to read the kept rank actions of player " + who.uuid(), failure);
                return;
            }
            if (lines.isEmpty()) {
                return;
            }
            scheduler.onEntity(who, () -> deliver(who, lines, true), () -> keep(who, lines));
        });
    }

    private boolean runHere(PlayerRef who, List<String> lines) {
        try {
            return runner.run(who, lines);
        } catch (RuntimeException failure) {
            log.error("rank actions failed for player " + who.uuid(), failure);
            return true;
        }
    }

    private void keep(PlayerRef who, List<String> lines) {
        List<String> kept = List.copyOf(lines);
        scheduler.async(() -> {
            try {
                pending.keep(who.uuid(), kept);
            } catch (RuntimeException failure) {
                log.error("failed to keep the rank actions of player " + who.uuid() + " for their next join", failure);
            }
        });
    }
}
