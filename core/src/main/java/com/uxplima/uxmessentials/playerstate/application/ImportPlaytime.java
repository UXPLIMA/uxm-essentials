package com.uxplima.uxmessentials.playerstate.application;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ImportPlaytime {

    private final PlaytimeRepository repository;
    private final Notifier notifier;
    private final Clock clock;

    public ImportPlaytime(PlaytimeRepository repository, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void importFor(PlayerRef actor, PlayerRef subject, Duration vanilla) {
        Objects.requireNonNull(actor, "actor");
        Duration added = credit(subject, vanilla);
        Duration total = total(subject);
        if (added.isZero()) {
            notifier.send(
                    actor,
                    PlayerstateMessageKey.PLAYTIME_IMPORT_NOTHING,
                    Map.of("player", subject.name(), "total", PlaytimeFormat.compact(total)));
            return;
        }
        notifier.send(
                actor,
                PlayerstateMessageKey.PLAYTIME_IMPORTED,
                Map.of(
                        "player", subject.name(),
                        "amount", PlaytimeFormat.compact(added),
                        "total", PlaytimeFormat.compact(total)));
    }

    public void importOnJoin(PlayerRef subject, Duration vanilla) {
        Objects.requireNonNull(subject, "subject");
        if (!repository.imported(subject.uuid())) {
            credit(subject, vanilla);
        }
    }

    public Duration credit(PlayerRef subject, Duration vanilla) {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(vanilla, "vanilla");
        long missing = vanilla.toSeconds() - total(subject).toSeconds();
        if (missing > 0) {
            repository.adjust(subject.uuid(), missing);
        }
        repository.markImported(subject.uuid());
        return Duration.ofSeconds(Math.max(0, missing));
    }

    public void startedAll(PlayerRef actor, int count) {
        notifier.send(actor, PlayerstateMessageKey.PLAYTIME_IMPORT_ALL_STARTED, Map.of("count", String.valueOf(count)));
    }

    public void finishedAll(PlayerRef actor, int credited, int count) {
        notifier.send(
                actor,
                PlayerstateMessageKey.PLAYTIME_IMPORT_ALL_DONE,
                Map.of("credited", String.valueOf(credited), "count", String.valueOf(count)));
    }

    private Duration total(PlayerRef subject) {
        return repository.summaryOf(subject.uuid(), LocalDate.now(clock)).totalCombined();
    }
}
