package com.uxplima.uxmessentials.moderation.application;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.port.StoredPermissions;
import com.uxplima.uxmessentials.shared.application.port.StoredPermissions.Answer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

final class TargetExemption {

    static final Duration WAIT = Duration.ofSeconds(2);

    static final Duration STORED_WAIT = Duration.ofSeconds(5);

    private final Permissions live;
    private final StoredPermissions stored;
    private final Scheduler scheduler;
    private final PlayerLookup players;

    TargetExemption(Permissions live, StoredPermissions stored, Scheduler scheduler, PlayerLookup players) {
        this.live = Objects.requireNonNull(live, "live");
        this.stored = Objects.requireNonNull(stored, "stored");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
    }

    CompletableFuture<Answer> read(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        if (target.isSystem()) {
            return CompletableFuture.completedFuture(Answer.NOT_HELD);
        }
        if (!players.isOnline(target.uuid())) {
            return fromStore(target);
        }
        if (scheduler.ownsEntity(target)) {
            return CompletableFuture.completedFuture(answer(live.read(target, ModerationGuard.EXEMPT_NODE)));
        }
        CompletableFuture<Answer> answer = new CompletableFuture<>();
        try {
            scheduler.onEntity(
                    target,
                    () -> answer.complete(answer(live.read(target, ModerationGuard.EXEMPT_NODE))),
                    () -> answer.complete(Answer.NO_ANSWER));
        } catch (RuntimeException refused) {
            answer.complete(Answer.NO_ANSWER);
        }
        return answer.completeOnTimeout(Answer.NO_ANSWER, WAIT.toMillis(), TimeUnit.MILLISECONDS);
    }

    private CompletableFuture<Answer> fromStore(PlayerRef target) {
        CompletableFuture<Answer> read;
        try {
            read = stored.read(target, ModerationGuard.EXEMPT_NODE);
        } catch (RuntimeException failed) {
            return CompletableFuture.completedFuture(Answer.NO_ANSWER);
        }
        return read.exceptionally(failed -> Answer.NO_ANSWER)
                .completeOnTimeout(Answer.NO_ANSWER, STORED_WAIT.toMillis(), TimeUnit.MILLISECONDS);
    }

    private static Answer answer(Optional<Boolean> read) {
        return read.map(held -> held ? Answer.HELD : Answer.NOT_HELD).orElse(Answer.NO_ANSWER);
    }
}
