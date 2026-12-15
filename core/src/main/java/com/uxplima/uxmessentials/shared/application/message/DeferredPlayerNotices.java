package com.uxplima.uxmessentials.shared.application.message;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PendingPlayerNotices;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.PlayerNotices;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerNotice;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class DeferredPlayerNotices implements PlayerNotices {

    private final PendingPlayerNotices pending;
    private final PlayerLookup players;
    private final Notifier notifier;
    private final Scheduler scheduler;
    private final Logger log;
    private final Clock clock;
    private final int shownAtOnce;

    public DeferredPlayerNotices(
            PendingPlayerNotices pending,
            PlayerLookup players,
            Notifier notifier,
            Scheduler scheduler,
            Logger log,
            Clock clock,
            int shownAtOnce) {
        this.pending = Objects.requireNonNull(pending, "pending");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (shownAtOnce < 1) {
            throw new IllegalArgumentException("shownAtOnce must be at least 1: " + shownAtOnce);
        }
        this.shownAtOnce = shownAtOnce;
    }

    @Override
    public void tell(PlayerRef recipient, MessageLine line) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(line, "line");
        PlayerNotice notice = new PlayerNotice(recipient.uuid(), line, clock.instant());
        boolean shown;
        try {
            shown = players.isOnline(recipient.uuid()) && show(recipient, notice);
        } catch (RuntimeException failure) {
            log.error("could not tell whether player " + recipient.uuid() + " is online", failure);
            shown = false;
        }
        if (!shown) {
            keep(notice);
        }
    }

    public int deliver(PlayerRef recipient) {
        Objects.requireNonNull(recipient, "recipient");
        List<PlayerNotice> kept;
        try {
            kept = pending.take(recipient.uuid());
        } catch (RuntimeException failure) {
            log.error("could not read the lines kept for player " + recipient.uuid(), failure);
            return 0;
        }
        int left = Math.max(0, kept.size() - shownAtOnce);
        List<PlayerNotice> shown = kept.subList(left, kept.size());
        if (left > 0) {
            List<PlayerNotice> older = List.copyOf(kept.subList(0, left));
            MessageLine more =
                    new MessageLine(SharedMessageKey.COMMON_NOTICES_MORE, Map.of("count", Integer.toString(left)));
            if (!players.isOnline(recipient.uuid()) || !show(recipient, more, () -> older.forEach(this::keep))) {
                older.forEach(this::keep);
            }
        }
        for (PlayerNotice notice : shown) {
            if (!players.isOnline(recipient.uuid()) || !show(recipient, notice)) {
                keep(notice);
            }
        }
        return kept.size();
    }

    private boolean show(PlayerRef recipient, PlayerNotice notice) {
        return show(recipient, notice.line(), () -> keep(notice));
    }

    private boolean show(PlayerRef recipient, MessageLine line, Runnable unshown) {
        try {
            notifier.send(recipient, line, () -> scheduler.async(unshown));
            return true;
        } catch (RuntimeException failure) {
            log.error(
                    "could not show player " + recipient.uuid() + " "
                            + line.key().key(),
                    failure);
            return false;
        }
    }

    private void keep(PlayerNotice notice) {
        try {
            pending.keep(notice);
        } catch (RuntimeException failure) {
            log.error(
                    "could not keep a line for player " + notice.recipient() + " "
                            + notice.line().key().key(),
                    failure);
        }
    }
}
