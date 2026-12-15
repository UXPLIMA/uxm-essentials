package com.uxplima.uxmessentials.vote.adapter.inbound.listener;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.ApplyQueuedRewards;
import com.uxplima.uxmessentials.vote.application.VoteReminderEligibility;
import com.uxplima.uxmessentials.vote.application.port.ReminderPreferences;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VoteJoinListener implements Listener {

    private final ApplyQueuedRewards applyQueuedRewards;
    private final VoteRepository repository;
    private final Scheduler scheduler;
    private final boolean autoClaim;
    private final boolean remindersEnabled;
    private final Duration loginDelay;
    private final @Nullable VoteReminderEligibility eligibility;

    private final @Nullable ReminderPreferences reminderPreferences;
    private final @Nullable Notifier notifier;

    public VoteJoinListener(ApplyQueuedRewards applyQueuedRewards, Scheduler scheduler) {
        this(applyQueuedRewards, null, scheduler, true, false, Duration.ZERO, null, null, null);
    }

    public VoteJoinListener(
            ApplyQueuedRewards applyQueuedRewards,
            @Nullable VoteRepository repository,
            Scheduler scheduler,
            boolean autoClaim,
            boolean remindersEnabled,
            Duration loginDelay,
            @Nullable VoteReminderEligibility eligibility,
            @Nullable ReminderPreferences reminderPreferences,
            @Nullable Notifier notifier) {
        this.applyQueuedRewards = Objects.requireNonNull(applyQueuedRewards, "applyQueuedRewards");
        this.repository = repository != null ? repository : NoopRepository.INSTANCE;
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.autoClaim = autoClaim;
        this.remindersEnabled = remindersEnabled;
        this.loginDelay = Objects.requireNonNull(loginDelay, "loginDelay");
        this.eligibility = eligibility;
        this.reminderPreferences = reminderPreferences;
        this.notifier = notifier;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerRef who = BukkitRefs.toRef(player);

        scheduler.async(() -> {
            if (autoClaim) {
                applyQueuedRewards.applyFor(who);
            }
            repository.totalsOf(who);
        });

        if (!remindersEnabled || eligibility == null || reminderPreferences == null || notifier == null) {
            return;
        }
        VoteReminderEligibility elig = eligibility;
        ReminderPreferences prefs = reminderPreferences;
        Notifier note = notifier;

        scheduler.asyncAfter(loginDelay, () -> {
            if (!elig.canVoteSomewhere(who, Instant.now())) {
                return;
            }
            scheduler.onEntity(who, () -> {
                if (Bukkit.getPlayer(who.uuid()) == null) {
                    return;
                }
                if (prefs.wantsReminders(who)) {
                    note.send(who, VoteMessageKey.VOTE_REMINDER);
                }
            });
        });
    }

    private static final class NoopRepository implements VoteRepository {
        static final NoopRepository INSTANCE = new NoopRepository();

        @Override
        public int partyCount() {
            return 0;
        }

        @Override
        public void setPartyCount(int count) {}

        @Override
        public int incrementAndGetPartyCount() {
            return 0;
        }

        @Override
        public void enqueue(com.uxplima.uxmessentials.vote.domain.QueuedReward reward) {}

        @Override
        public java.util.List<com.uxplima.uxmessentials.vote.domain.QueuedReward> drainFor(PlayerRef player) {
            return java.util.List.of();
        }

        @Override
        public boolean hasPending(PlayerRef player) {
            return false;
        }

        @Override
        public int queuedCount(PlayerRef player) {
            return 0;
        }

        @Override
        public com.uxplima.uxmessentials.vote.domain.VoteTally totalsOf(PlayerRef player) {
            return com.uxplima.uxmessentials.vote.domain.VoteTally.empty();
        }

        @Override
        public void saveTotals(PlayerRef player, com.uxplima.uxmessentials.vote.domain.VoteTally tally) {}

        @Override
        public Map<UUID, com.uxplima.uxmessentials.vote.domain.VoteTally> allTotals() {
            return Map.of();
        }

        @Override
        public java.util.List<com.uxplima.uxmessentials.vote.application.port.VoteRanking> topVoters(
                com.uxplima.uxmessentials.vote.domain.VotePeriod period, int limit) {
            return java.util.List.of();
        }

        @Override
        public void markPartyParticipant(PlayerRef player) {}

        @Override
        public java.util.Set<java.util.UUID> partyParticipants() {
            return java.util.Set.of();
        }

        @Override
        public void clearPartyParticipants() {}

        @Override
        public long partyPeriodKey() {
            return 0L;
        }

        @Override
        public void setPartyPeriodKey(long key) {}

        @Override
        public int thresholdOverride() {
            return 0;
        }

        @Override
        public void setThresholdOverride(int override) {}

        @Override
        public boolean claimPartyFire(int threshold) {
            return false;
        }

        @Override
        public void resetTotals(PlayerRef player) {}

        @Override
        public java.util.Optional<Instant> lastVoteAtSite(PlayerRef player, String site) {
            return java.util.Optional.empty();
        }

        @Override
        public void recordLastVoteAtSite(PlayerRef player, String site, Instant at) {}
    }
}
