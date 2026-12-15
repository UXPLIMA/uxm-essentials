package com.uxplima.uxmessentials.moderation.application;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

final class GuardedWrite {

    private static final int ATTEMPTS = 8;

    private GuardedWrite() {}

    sealed interface Landing<R> permits Stored, Kept {}

    record Stored<R>(boolean replacedRunning) implements Landing<R> {}

    record Kept<R>(R running) implements Landing<R> {

        Kept {
            Objects.requireNonNull(running, "running");
        }
    }

    interface Row<S, R> {

        S read();

        Optional<R> inForce(S state, Instant now);

        boolean replace(S expected);
    }

    static Row<TempbanState, TempbanState.Active> ban(
            ModerationRepository repository, PlayerRef target, TempbanState.Active ban) {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(ban, "ban");
        return new Row<>() {
            @Override
            public TempbanState read() {
                return repository.loadTempban(target);
            }

            @Override
            public Optional<TempbanState.Active> inForce(TempbanState state, Instant now) {
                return state instanceof TempbanState.Active active && active.isActiveAt(now)
                        ? Optional.of(active)
                        : Optional.empty();
            }

            @Override
            public boolean replace(TempbanState expected) {
                return repository.replaceTempban(target, expected, ban);
            }

            @Override
            public String toString() {
                return "the ban of " + target.uuid();
            }
        };
    }

    static Row<MuteState, MuteState> mute(ModerationRepository repository, PlayerRef target, MuteState mute) {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(mute, "mute");
        return new Row<>() {
            @Override
            public MuteState read() {
                return repository.loadMute(target);
            }

            @Override
            public Optional<MuteState> inForce(MuteState state, Instant now) {
                return state.isActiveAt(now) ? Optional.of(state) : Optional.empty();
            }

            @Override
            public boolean replace(MuteState expected) {
                return repository.replaceMute(target, expected, mute);
            }

            @Override
            public String toString() {
                return "the mute of " + target.uuid();
            }
        };
    }

    static Row<Optional<IpBan>, IpBan> ipBan(ModerationRepository repository, IpBan ban) {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(ban, "ban");
        return new Row<>() {
            @Override
            public Optional<IpBan> read() {
                return repository.loadIpBan(ban.ip());
            }

            @Override
            public Optional<IpBan> inForce(Optional<IpBan> state, Instant now) {
                return state.filter(stored -> stored.isActiveAt(now));
            }

            @Override
            public boolean replace(Optional<IpBan> expected) {
                return repository.replaceIpBan(expected, ban);
            }

            @Override
            public String toString() {
                return "the ip ban of " + ban.ip();
            }
        };
    }

    static Landing<TempbanState.Active> storeBan(
            ModerationRepository repository,
            PlayerRef target,
            TempbanState.Active ban,
            Instant now,
            Predicate<TempbanState.Active> keeps) {
        repository.ensureUserExists(target, now);
        return store(ban(repository, target, ban), now, keeps);
    }

    static Landing<MuteState> storeMute(
            ModerationRepository repository,
            PlayerRef target,
            MuteState mute,
            Instant now,
            Predicate<MuteState> keeps) {
        repository.ensureUserExists(target, now);
        return store(mute(repository, target, mute), now, keeps);
    }

    static void tellBanKept(
            Notifier notifier, PlayerRef told, PlayerRef target, TempbanState.Active running, Instant now) {
        tellKept(
                notifier,
                told,
                SanctionStrength.endOf(running),
                now,
                ModerationMessageKey.BAN_ALREADY_PERMANENT,
                ModerationMessageKey.BAN_ALREADY_LONGER,
                Map.of("player", target.name()));
    }

    static void tellIpBanKept(Notifier notifier, PlayerRef told, IpBan running, Instant now) {
        tellKept(
                notifier,
                told,
                running.until(),
                now,
                ModerationMessageKey.BANIP_ALREADY_PERMANENT,
                ModerationMessageKey.BANIP_ALREADY_LONGER,
                Map.of("ip", running.ip()));
    }

    static <S, R> Landing<R> store(Row<S, R> row, Instant now, Predicate<R> keeps) {
        Objects.requireNonNull(row, "row");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(keeps, "keeps");
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            S current = row.read();
            Optional<R> running = row.inForce(current, now);
            if (running.isPresent() && keeps.test(running.get())) {
                return new Kept<>(running.get());
            }
            if (row.replace(current)) {
                return new Stored<>(running.isPresent());
            }
        }
        throw new IllegalStateException(row + " kept changing under the write");
    }

    static <R> Predicate<R> outlasting(Optional<Instant> proposedEnd, Function<R, Optional<Instant>> endOf) {
        Objects.requireNonNull(proposedEnd, "proposedEnd");
        Objects.requireNonNull(endOf, "endOf");
        return running -> SanctionStrength.outlasts(endOf.apply(running), proposedEnd);
    }

    static <R> Predicate<R> notOutlastedBy(Optional<Instant> proposedEnd, Function<R, Optional<Instant>> endOf) {
        Objects.requireNonNull(proposedEnd, "proposedEnd");
        Objects.requireNonNull(endOf, "endOf");
        return running -> !SanctionStrength.outlasts(proposedEnd, endOf.apply(running));
    }

    static void tellKept(
            Notifier notifier,
            PlayerRef told,
            Optional<Instant> runningEnd,
            Instant now,
            MessageKey permanent,
            MessageKey timed,
            Map<String, String> subject) {
        Objects.requireNonNull(notifier, "notifier");
        Objects.requireNonNull(told, "told");
        Objects.requireNonNull(runningEnd, "runningEnd");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(permanent, "permanent");
        Objects.requireNonNull(timed, "timed");
        Objects.requireNonNull(subject, "subject");
        if (runningEnd.isEmpty()) {
            notifier.send(told, permanent, subject);
            return;
        }
        Map<String, String> placeholders = new HashMap<>(subject);
        placeholders.put("remaining", SanctionDuration.format(wholeMinutes(Duration.between(now, runningEnd.get()))));
        notifier.send(told, timed, Map.copyOf(placeholders));
    }

    private static Duration wholeMinutes(Duration left) {
        long minutes = (left.toSeconds() + 59) / 60;
        return Duration.ofMinutes(minutes);
    }
}
