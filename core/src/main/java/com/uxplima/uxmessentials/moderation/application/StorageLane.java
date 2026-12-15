package com.uxplima.uxmessentials.moderation.application;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.PermissionScope;
import com.uxplima.uxmessentials.shared.application.permission.PermissionSnapshot;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.port.StoredPermissions;
import com.uxplima.uxmessentials.shared.application.port.StoredPermissions.Answer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import org.jspecify.annotations.Nullable;

public final class StorageLane {

    private final Scheduler scheduler;
    private final Notifier notifier;
    private final Permissions permissions;
    private final Logger log;
    private final TargetExemption exemption;
    private final ConcurrentMap<UUID, CompletableFuture<Void>> tails = new ConcurrentHashMap<>();

    public StorageLane(
            Scheduler scheduler,
            Notifier notifier,
            Permissions permissions,
            StoredPermissions stored,
            PlayerLookup players,
            Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.log = Objects.requireNonNull(log, "log");
        this.exemption = new TargetExemption(
                permissions,
                Objects.requireNonNull(stored, "stored"),
                scheduler,
                Objects.requireNonNull(players, "players"));
    }

    public void run(PlayerRef actor, Runnable work) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(work, "work");
        PermissionSnapshot answers = LanePermissions.capture(permissions, actor).build();
        scheduler.async(() -> guarded(actor, answers, work));
    }

    public void run(PlayerRef actor, Collection<PlayerRef> targets, Runnable work) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(work, "work");
        PermissionSnapshot.Builder answers = LanePermissions.capture(permissions, actor);
        Map<PlayerRef, CompletableFuture<Answer>> exempt = new LinkedHashMap<>();
        for (PlayerRef target : targets) {
            exempt.put(target, exemption.read(target));
        }
        var unused = CompletableFuture.allOf(exempt.values().toArray(CompletableFuture[]::new))
                .thenRunAsync(
                        () -> {
                            exempt.forEach((target, read) -> withExemption(answers, actor, target, read));
                            guarded(actor, answers.build(), work);
                        },
                        scheduler::async)
                .exceptionally(failure -> {
                    log.error("event=moderation_lane_dropped actor=" + actor.name(), failure);
                    return null;
                });
    }

    public void run(PlayerRef actor, PlayerRef target, Runnable work) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(work, "work");
        PermissionSnapshot.Builder answers = LanePermissions.capture(permissions, actor);
        CompletableFuture<Answer> exempt = exemption.read(target);
        after(
                target.uuid(),
                actor,
                exempt,
                () -> guarded(
                        actor, withExemption(answers, actor, target, exempt).build(), work),
                dropped -> {});
    }

    public void lift(PlayerRef actor, PlayerRef target, Runnable work) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(work, "work");
        PermissionSnapshot answers = LanePermissions.capture(permissions, actor).build();
        after(
                target.uuid(),
                actor,
                CompletableFuture.completedFuture(null),
                () -> guarded(actor, answers, work),
                dropped -> {});
    }

    public void background(PlayerRef player, Runnable work) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(work, "work");
        after(
                player.uuid(),
                player,
                CompletableFuture.completedFuture(null),
                () -> {
                    try {
                        work.run();
                    } catch (RuntimeException failure) {
                        log.error("event=moderation_lane_failed player=" + player.name(), failure);
                    }
                },
                dropped -> {});
    }

    public <T> CompletableFuture<T> supply(PlayerRef actor, PlayerRef target, Supplier<T> work) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(work, "work");
        PermissionSnapshot.Builder answers = LanePermissions.capture(permissions, actor);
        CompletableFuture<Answer> exempt = exemption.read(target);
        CompletableFuture<T> answer = new CompletableFuture<>();
        after(
                target.uuid(),
                actor,
                exempt,
                () -> PermissionScope.runWith(
                        withExemption(answers, actor, target, exempt).build(), () -> {
                            try {
                                answer.complete(work.get());
                            } catch (RuntimeException failure) {
                                answer.completeExceptionally(failure);
                            }
                        }),
                answer::completeExceptionally);
        return answer;
    }

    private void after(
            UUID key, PlayerRef actor, CompletableFuture<?> ready, Runnable task, Consumer<Throwable> dropped) {
        CompletableFuture<Void> gate = new CompletableFuture<>();
        CompletableFuture<Void> tail = tails.compute(
                key,
                (unused, previous) -> chained(gate, previous)
                        .thenCombine(ready.handle((value, failure) -> null), (before, readyNow) -> before)
                        .thenRunAsync(task, scheduler::async));
        gate.complete(null);
        var unused = tail.whenComplete((ignored, failure) -> {
            tails.remove(key, tail);
            if (failure != null) {
                log.error("event=moderation_lane_dropped actor=" + actor.name(), failure);
                dropped.accept(failure);
            }
        });
    }

    private static CompletableFuture<@Nullable Object> chained(
            CompletableFuture<Void> gate, @Nullable CompletableFuture<Void> previous) {
        CompletableFuture<Void> before = previous == null ? gate : gate.thenCompose(ignored -> previous);
        return before.handle((ignored, failure) -> null);
    }

    private PermissionSnapshot.Builder withExemption(
            PermissionSnapshot.Builder answers, PlayerRef actor, PlayerRef target, CompletableFuture<Answer> exempt) {
        Answer read = exempt.getNow(Answer.NO_ANSWER);
        switch (read) {
            case HELD, NOT_HELD -> {}
            case NO_ANSWER -> {
                log.warn("event=moderation_exemption_unread actor={} target={}", actor.name(), target.name());
                notifier.send(actor, ModerationMessageKey.TARGET_EXEMPTION_UNREAD, Map.of("player", target.name()));
            }
            case NO_SOURCE -> {
                log.warn("event=moderation_exemption_unknowable actor={} target={}", actor.name(), target.name());
                notifier.send(actor, ModerationMessageKey.TARGET_EXEMPTION_UNKNOWN, Map.of("player", target.name()));
            }
        }
        return answers.answered(target, ModerationGuard.EXEMPT_NODE, read != Answer.NOT_HELD);
    }

    private void guarded(PlayerRef actor, PermissionSnapshot answers, Runnable work) {
        try {
            PermissionScope.runWith(answers, work);
        } catch (RuntimeException failure) {
            log.error("event=moderation_lane_failed actor=" + actor.name(), failure);
            notifier.send(actor, SharedMessageKey.COMMAND_ERROR);
        }
    }
}
