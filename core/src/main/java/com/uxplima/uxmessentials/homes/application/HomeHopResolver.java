package com.uxplima.uxmessentials.homes.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.homes.application.port.HomeEconomy;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeSafetyChecker;
import com.uxplima.uxmessentials.homes.application.port.HomeTeleporter;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopNotice;
import com.uxplima.uxmessentials.shared.application.hop.HopNotices;
import com.uxplima.uxmessentials.shared.application.hop.HopResolution;
import com.uxplima.uxmessentials.shared.application.hop.HopResolver;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class HomeHopResolver implements HopResolver {

    static final String BYPASS_UNSAFE = DestinationPermissions.HOME_BYPASS_UNSAFE;

    private static final HopNotices NOTICES = new HopNotices(
            "home",
            Map.of(
                    HopNotice.SENDING, HomesMessageKey.HOME_CROSS_SERVER_SENDING,
                    HopNotice.ARRIVED, HomesMessageKey.HOME_CROSS_SERVER_ARRIVED,
                    HopNotice.TIMED_OUT, HomesMessageKey.HOME_CROSS_SERVER_TIMED_OUT,
                    HopNotice.MISROUTED, HomesMessageKey.HOME_CROSS_SERVER_MISROUTED,
                    HopNotice.FAILED, HomesMessageKey.HOME_CROSS_SERVER_FAILED,
                    HopNotice.UNAVAILABLE, HomesMessageKey.HOME_CROSS_SERVER_UNAVAILABLE,
                    HopNotice.BUSY, SharedMessageKey.COMMON_HOP_BUSY,
                    HopNotice.REFUNDED, HomesMessageKey.HOME_CROSS_SERVER_REFUNDED));

    private final HomeRepository repository;
    private final HomeTeleporter teleporter;
    private final Optional<HomeEconomy> economy;
    private final HomeSafetyChecker safety;
    private final ClaimService claims;
    private final boolean guardUnsafe;
    private final Permissions permissions;
    private final Notifier notifier;
    private final Scheduler scheduler;
    private final String localServer;

    public HomeHopResolver(
            HomeRepository repository,
            HomeTeleporter teleporter,
            Optional<HomeEconomy> economy,
            HomeSafetyChecker safety,
            ClaimService claims,
            boolean guardUnsafe,
            Permissions permissions,
            Notifier notifier,
            Scheduler scheduler,
            String localServer) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.safety = Objects.requireNonNull(safety, "safety");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.guardUnsafe = guardUnsafe;
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
    }

    @Override
    public HopKind kind() {
        return HopKind.HOME;
    }

    @Override
    public HopNotices notices() {
        return NOTICES;
    }

    @Override
    public String label(PendingHop hop) {
        Optional<Key> key = Key.parse(hop.target());
        if (key.isEmpty()) {
            return hop.target();
        }
        return find(key.get()).map(HomeHops::labelOf).orElseGet(() -> key.get().slotNumber());
    }

    @Override
    public HopResolution resolve(PendingHop hop) {
        Optional<Key> key = Key.parse(hop.target());
        if (key.isEmpty()) {
            return HopResolution.unreachable(hop.target());
        }
        Optional<Home> found = find(key.get());
        if (found.isEmpty() || !isHere(found.get())) {
            return HopResolution.unreachable(
                    found.map(HomeHops::labelOf).orElseGet(() -> key.get().slotNumber()));
        }
        Home home = found.get();
        return HopResolution.landsAt(
                HomeHops.labelOf(home), (who, onLanded, onMissed) -> land(who, home, onLanded, onMissed));
    }

    private Optional<Home> find(Key key) {
        return repository.findSlot(new PlayerRef(key.owner(), key.owner().toString()), key.slot());
    }

    private void land(PlayerRef who, Home home, Runnable onLanded, Runnable onMissed) {
        scheduler.onRegion(
                home.location(),
                () -> {
                    Optional<MessageKey> refusal = refusal(who, home);
                    try {
                        scheduler.onEntity(
                                who, () -> arriveUnlessRefused(who, home, refusal, onLanded, onMissed), onMissed);
                    } catch (RuntimeException unscheduled) {
                        onMissed.run();
                    }
                },
                onMissed);
    }

    private Optional<MessageKey> refusal(PlayerRef who, Home home) {
        if (!who.equals(home.owner())) {
            return Optional.empty();
        }
        try {
            ClaimDecision access = claims.canAccess(who, home.location());
            if (!access.allowed()) {
                return Optional.of(claimKey(access));
            }
            if (guardUnsafe && safety.isUnsafe(home.location()) && !permissions.has(who, BYPASS_UNSAFE)) {
                return Optional.of(HomesMessageKey.HOME_CROSS_SERVER_UNSAFE);
            }
            return Optional.empty();
        } catch (RuntimeException unreadable) {
            return Optional.of(HomesMessageKey.HOME_CROSS_SERVER_FAILED);
        }
    }

    private void arriveUnlessRefused(
            PlayerRef who, Home home, Optional<MessageKey> refusal, Runnable onLanded, Runnable onMissed) {
        if (refusal.isPresent()) {
            if (refusal.get() != HomesMessageKey.HOME_CROSS_SERVER_FAILED) {
                notifier.send(who, refusal.get(), Map.of("home", HomeHops.labelOf(home)));
            }
            onMissed.run();
            return;
        }
        teleporter.arrive(who, home, onLanded, onMissed);
    }

    private static MessageKey claimKey(ClaimDecision decision) {
        return switch (decision) {
            case DENIED_FOREIGN -> HomesMessageKey.HOME_CLAIM_FOREIGN;
            case DENIED_REQUIRED -> HomesMessageKey.HOME_CLAIM_REQUIRED;
            case DENIED_TOO_CLOSE -> HomesMessageKey.HOME_CLAIM_TOO_CLOSE;
            case DENIED_ACCESS, ALLOWED -> HomesMessageKey.HOME_CLAIM_ACCESS_DENIED;
        };
    }

    @Override
    public boolean refund(PlayerRef who, HopCharge charge) {
        return economy.isPresent() && economy.get().refund(who, charge.amount(), charge.currencyId());
    }

    @Override
    public boolean settle(PlayerRef who, HopSettlement settlement, HopCharge charge) {
        return false;
    }

    private boolean isHere(Home home) {
        return home.knownServer().map(localServer::equals).orElse(false);
    }

    private record Key(UUID owner, HomeSlot slot) {

        static Optional<Key> parse(String target) {
            int colon = target.lastIndexOf(':');
            if (colon <= 0) {
                return Optional.empty();
            }
            try {
                UUID owner = UUID.fromString(target.substring(0, colon));
                int index = Integer.parseInt(target.substring(colon + 1));
                return index < 0 ? Optional.empty() : Optional.of(new Key(owner, HomeSlot.of(index)));
            } catch (IllegalArgumentException malformed) {
                return Optional.empty();
            }
        }

        String slotNumber() {
            return Integer.toString(slot.displayNumber());
        }
    }
}
