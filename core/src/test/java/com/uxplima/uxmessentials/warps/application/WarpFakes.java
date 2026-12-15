package com.uxplima.uxmessentials.warps.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.application.TeleportSettings;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.testing.RecordingEvents;
import com.uxplima.uxmessentials.testing.RecordingNotifier;
import com.uxplima.uxmessentials.warps.application.port.WarpEconomy;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.application.port.WarpTeleporter;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import org.jspecify.annotations.Nullable;

final class WarpFakes {

    private static final Warmups.WarmupHandle DONE = new Warmups.WarmupHandle() {
        @Override
        public void cancel() {}

        @Override
        public boolean isComplete() {
            return true;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }
    };

    private WarpFakes() {}

    static TeleportEngine engine(
            Cooldowns cooldowns, RecordingNotifier notifier, java.util.function.BooleanSupplier tagged) {
        return new TeleportEngine(
                cooldowns,
                (who, kind, onComplete, onCancel) -> {
                    onComplete.run();
                    return DONE;
                },
                (who, destination, kind) -> {},
                notifier.notifier(),
                new RecordingEvents(),
                new TeleportSettings(new Defaults()),
                who -> false,
                who -> tagged.getAsBoolean());
    }

    static final class Warps implements WarpRepository {

        private final Map<String, Warp> byName = new HashMap<>();

        void put(Warp warp) {
            byName.put(warp.name().value(), warp);
        }

        long visitors(WarpName name) {
            return find(name).map(Warp::visitors).orElse(0L);
        }

        @Override
        public Optional<Warp> find(WarpName name) {
            return Optional.ofNullable(byName.get(name.value()));
        }

        @Override
        public List<Warp> all() {
            return List.copyOf(byName.values());
        }

        @Override
        public boolean exists(WarpName name) {
            return byName.containsKey(name.value());
        }

        @Override
        public void save(Warp warp) {
            put(warp);
        }

        @Override
        public void delete(WarpName name) {
            byName.remove(name.value());
        }

        @Override
        public void rate(WarpName name, UUID player, double rating) {}

        @Override
        public double averageRating(WarpName name) {
            return 0;
        }
    }

    static final class Purse implements WarpEconomy {

        BigDecimal wallet = BigDecimal.ZERO;
        int charges;
        int refunds;
        boolean refundFails;

        @Override
        public boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId) {
            return wallet.compareTo(amount) >= 0;
        }

        @Override
        public Optional<String> debit(PlayerRef who, BigDecimal amount, String currencyId) {
            if (!canAfford(who, amount, currencyId)) {
                return Optional.empty();
            }
            wallet = wallet.subtract(amount);
            charges++;
            return Optional.of(currencyId);
        }

        @Override
        public boolean refund(PlayerRef who, BigDecimal amount, String currencyId) {
            if (refundFails) {
                return false;
            }
            wallet = wallet.add(amount);
            refunds++;
            return true;
        }
    }

    static final class Moves implements WarpTeleporter {

        final List<String> made = new ArrayList<>();
        boolean refuses;
        final List<CompletableFuture<TeleportOutcome>> held = new ArrayList<>();

        boolean holds;

        boolean throwsOnTeleport;

        boolean throwsOnArrive;

        @Nullable TeleportEngine engine;

        @Override
        public boolean admits(PlayerRef who, Warp warp) {
            TeleportEngine through = engine;
            return through == null
                    || through.gateHop(who, destinationOf(warp), TeleportKind.WARP)
                            .isOk();
        }

        @Override
        public CompletionStage<TeleportOutcome> teleportTo(PlayerRef who, Warp warp) {
            if (throwsOnTeleport) {
                throw new IllegalStateException("the launch failed");
            }
            CompletableFuture<TeleportOutcome> outcome = new CompletableFuture<>();
            if (holds) {
                held.add(outcome);
                return outcome;
            }
            TeleportEngine through = engine;
            if (through == null) {
                made.add(who.name() + "->" + warp.name().value());
                outcome.complete(TeleportOutcome.LANDED);
                return outcome;
            }
            if (through.launch(who, destinationOf(warp), TeleportKind.WARP, outcome::complete)
                    .isOk()) {
                made.add(who.name() + "->" + warp.name().value());
            }
            return outcome;
        }

        void finish(TeleportOutcome outcome) {
            held.remove(0).complete(outcome);
        }

        @Override
        public void arrive(PlayerRef who, Warp warp, Runnable onLanded, Runnable onMissed) {
            if (throwsOnArrive) {
                throw new IllegalStateException("the jail lookup failed");
            }
            if (refuses) {
                onMissed.run();
                return;
            }
            Runnable landed = () -> {
                made.add(who.name() + "->" + warp.name().value());
                onLanded.run();
            };
            TeleportEngine through = engine;
            if (through == null) {
                landed.run();
                return;
            }
            if (through.arriveImmediately(who, destinationOf(warp), TeleportKind.WARP, landed, onMissed)
                    .isErr()) {
                onMissed.run();
            }
        }

        private static Destination destinationOf(Warp warp) {
            return Destination.at(warp.location(), Optional.empty(), warp.ownCooldown());
        }
    }

    static final class Online implements PlayerLookup {

        final java.util.Set<UUID> here = new java.util.HashSet<>();

        @Override
        public Optional<PlayerRef> findOnlineByName(String name) {
            return Optional.empty();
        }

        @Override
        public Optional<PlayerRef> findByUuid(UUID uuid) {
            return Optional.empty();
        }

        @Override
        public boolean isOnline(UUID uuid) {
            return here.contains(uuid);
        }
    }

    static final class Defaults implements ConfigStore {

        @Override
        public boolean getBoolean(String path, boolean fallback) {
            return fallback;
        }

        @Override
        public String getString(String path, String fallback) {
            return fallback;
        }

        @Override
        public int getInt(String path, int fallback) {
            return fallback;
        }
    }
}
