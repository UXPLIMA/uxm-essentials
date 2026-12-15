package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.persistence.vote.CachedVoteRepository;
import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.VoteCounterChanged;
import com.uxplima.uxmessentials.shared.network.VotePartyFired;
import com.uxplima.uxmessentials.shared.network.VoteRewardsQueued;
import com.uxplima.uxmessentials.vote.application.RewardNetworkParty;
import com.uxplima.uxmessentials.vote.application.port.ForwardingVoteRepository;
import com.uxplima.uxmessentials.vote.application.port.RemoteVoter;
import com.uxplima.uxmessentials.vote.application.port.VoteBroadcaster;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.event.VotePartyTriggered;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VoteSync {

    static final int MAX_VOTERS_ON_WIRE = 1000;

    static final Duration LATE_COPY_GRACE = Duration.ofSeconds(60);

    private VoteSync() {}

    public static RemoteVoter remoteVoter(BusPublisher bus, Logger log, Clock clock, boolean bothCarriers) {
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(clock, "clock");
        return (voter, serviceName) -> {
            try {
                bus.publish(new VoteRewardsQueued(
                        bus.serverId(), UUID.randomUUID(), voter.uuid(), serviceName, clock.instant(), bothCarriers));
            } catch (RuntimeException failure) {
                log.error("failed to announce the queued vote rewards of player " + voter.uuid(), failure);
            }
        };
    }

    public static RemoteSyncListener queuedListener(
            BiConsumer<PlayerRef, String> pay,
            PlayerLookup players,
            NetworkPresence presence,
            Scheduler scheduler,
            Instant listeningSince) {
        Objects.requireNonNull(pay, "pay");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(listeningSince, "listeningSince");
        Instant lateBefore = listeningSince.equals(Instant.MIN) ? Instant.MIN : listeningSince.minus(LATE_COPY_GRACE);
        RecentIds paid = new RecentIds();
        return message -> {
            if (message instanceof VoteRewardsQueued queued
                    && !queued.sentBefore(lateBefore)
                    && isHere(queued.player(), players, presence)
                    && paid.firstTime(queued.voteId())) {
                players.findByUuid(queued.player())
                        .ifPresent(voter -> scheduler.async(() -> {
                            if (players.isOnline(voter.uuid())) {
                                pay.accept(voter, queued.service());
                            }
                        }));
            }
        };
    }

    private static boolean isHere(UUID player, PlayerLookup players, NetworkPresence presence) {
        if (!players.isOnline(player)) {
            return false;
        }
        String here = presence.localServer();
        return presence.find(player).map(OnlinePlayer::server).map(here::equals).orElse(true);
    }

    public static VoteRepository repository(CachedVoteRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(
            Runnable dropCachedCounter,
            VoteBroadcaster broadcaster,
            Set<BroadcastChannel> channels,
            RewardNetworkParty rewards,
            Instant listeningSince) {
        Objects.requireNonNull(dropCachedCounter, "dropCachedCounter");
        Objects.requireNonNull(broadcaster, "broadcaster");
        Objects.requireNonNull(channels, "channels");
        Objects.requireNonNull(rewards, "rewards");
        Objects.requireNonNull(listeningSince, "listeningSince");
        Instant lateBefore = listeningSince.equals(Instant.MIN) ? Instant.MIN : listeningSince.minus(LATE_COPY_GRACE);
        Set<BroadcastChannel> safeChannels = Set.copyOf(channels);
        RecentIds celebrated = new RecentIds();
        return message -> {
            if (message instanceof VoteCounterChanged) {
                dropCachedCounter.run();
            } else if (message instanceof VotePartyFired fired
                    && !fired.firedBefore(lateBefore)
                    && firstCopy(fired, celebrated)) {
                dropCachedCounter.run();
                broadcaster.broadcast(
                        VoteMessageKey.VOTEPARTY_REACHED,
                        Map.of("threshold", Integer.toString(fired.threshold())),
                        safeChannels);
                switch (fired.reach()) {
                    case EVERYONE -> rewards.rewardEveryone();
                    case VOTERS -> rewards.rewardVoters(fired.voters());
                    case NONE -> {}
                }
            }
        };
    }

    private static boolean firstCopy(VotePartyFired fired, RecentIds celebrated) {
        return !fired.identified() || celebrated.firstTime(fired.partyId());
    }

    public static Consumer<DomainEvent> partyPublisher(BusPublisher bus, Clock clock, boolean bothCarriers) {
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(clock, "clock");
        return event -> {
            if (event instanceof VotePartyTriggered triggered) {
                bus.publish(fired(bus.serverId(), triggered, clock.instant(), bothCarriers));
            }
        };
    }

    private static VotePartyFired fired(
            String origin, VotePartyTriggered triggered, Instant firedAt, boolean bothCarriers) {
        UUID party = UUID.randomUUID();
        int threshold = triggered.threshold();
        VotePartyFired.Reach reach;
        Set<UUID> voters = Set.of();
        if (!triggered.onlyVoters()) {
            reach = VotePartyFired.Reach.EVERYONE;
        } else if (triggered.absentVoters().size() > MAX_VOTERS_ON_WIRE) {
            reach = VotePartyFired.Reach.NONE;
        } else {
            reach = VotePartyFired.Reach.VOTERS;
            voters = triggered.absentVoters();
        }
        return new VotePartyFired(origin, party, threshold, reach, voters, firedAt, bothCarriers);
    }

    private static final class Broadcasting extends ForwardingVoteRepository {

        private final BusPublisher bus;

        Broadcasting(VoteRepository delegate, BusPublisher bus) {
            super(delegate);
            this.bus = bus;
        }

        @Override
        public void setPartyCount(int count) {
            delegate.setPartyCount(count);
            announce();
        }

        @Override
        public int incrementAndGetPartyCount() {
            int updated = delegate.incrementAndGetPartyCount();
            announce();
            return updated;
        }

        @Override
        public boolean claimPartyFire(int threshold) {
            boolean won = delegate.claimPartyFire(threshold);
            announce();
            return won;
        }

        private void announce() {
            bus.publish(new VoteCounterChanged(bus.serverId()));
        }
    }
}
