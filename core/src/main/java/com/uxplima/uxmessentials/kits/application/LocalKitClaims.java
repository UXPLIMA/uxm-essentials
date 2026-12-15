package com.uxplima.uxmessentials.kits.application;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.uxmessentials.kits.application.port.KitClaimStore;
import com.uxplima.uxmessentials.kits.application.port.PendingKitResets;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class LocalKitClaims implements KitClaimStore {

    private static final int READ_ATTEMPTS = 3;

    private final KitClaimStore stamps;
    private final PlayerClaimLedger ledger;
    private final PendingKitResets pending;
    private final PlayerLookup players;
    private final Scheduler scheduler;
    private final Logger log;
    private final ConcurrentHashMap<UUID, Set<KitId>> waiting = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Set<String>> resetsAtJoin = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Set<KitId>> releasing = new ConcurrentHashMap<>();
    private final Set<UUID> releasingAll = ConcurrentHashMap.newKeySet();
    private final AtomicLong resets = new AtomicLong();

    public LocalKitClaims(
            KitClaimStore stamps,
            PlayerClaimLedger ledger,
            PendingKitResets pending,
            PlayerLookup players,
            Scheduler scheduler,
            Logger log) {
        this.stamps = Objects.requireNonNull(stamps, "stamps");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean hasClaimed(PlayerRef who, KitId kit) {
        return stamps.hasClaimed(who, kit);
    }

    @Override
    public void markClaimed(PlayerRef who, KitId kit) {
        stamps.markClaimed(who, kit);
    }

    @Override
    public void reset(PlayerRef who, KitId kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        releasing.compute(who.uuid(), (id, kits) -> {
            Set<KitId> held = kits == null ? ConcurrentHashMap.newKeySet() : kits;
            held.add(kit);
            return held;
        });
        resets.incrementAndGet();
        stampsOrLater(who, kit.value(), () -> stamps.reset(who, kit));
        drop(waiting, who.uuid(), kit);
        release(who, () -> ledger.releaseKit(who.uuid(), kit.value()), () -> drop(releasing, who.uuid(), kit));
    }

    @Override
    public void resetAll(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        releasingAll.add(who.uuid());
        resets.incrementAndGet();
        stampsOrLater(who, PendingKitResets.ALL, () -> stamps.resetAll(who));
        waiting.remove(who.uuid());
        release(who, () -> ledger.releaseAllKits(who.uuid()), () -> releasingAll.remove(who.uuid()));
    }

    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        for (int attempt = 0; attempt < READ_ATTEMPTS; attempt++) {
            long before = resets.get();
            Set<String> recorded;
            try {
                recorded = ledger.kits(player);
            } catch (RuntimeException unreachable) {
                log.warn(
                        "event=kit_claims_read_failed player={} reason={}; recorded one-time kit claims wait for the"
                                + " next login",
                        player,
                        String.valueOf(unreachable.getMessage()));
                return;
            }
            hold(player, recorded);
            if (resets.get() == before) {
                break;
            }
        }
        takeResets(player);
    }

    private void takeResets(UUID player) {
        Set<String> kept;
        try {
            kept = pending.take(player);
        } catch (RuntimeException unreachable) {
            log.warn(
                    "event=kit_resets_read_failed player={} reason={}; kept kit resets wait for the next login",
                    player,
                    String.valueOf(unreachable.getMessage()));
            return;
        }
        if (!kept.isEmpty()) {
            resetsAtJoin
                    .computeIfAbsent(player, id -> ConcurrentHashMap.newKeySet())
                    .addAll(kept);
        }
    }

    private void stampsOrLater(PlayerRef who, String kit, Runnable clear) {
        if (players.isOnline(who.uuid())) {
            clear.run();
            return;
        }
        scheduler.async(() -> keep(who.uuid(), Set.of(kit)));
    }

    private void keep(UUID player, Set<String> kits) {
        try {
            for (String kit : kits) {
                pending.keep(player, kit);
            }
        } catch (RuntimeException failure) {
            log.warn(
                    "event=kit_reset_keep_failed player={} reason={}; run /kit reset again",
                    player,
                    String.valueOf(failure.getMessage()));
        }
    }

    private void hold(UUID player, Set<String> recorded) {
        Set<KitId> kits = ConcurrentHashMap.newKeySet();
        for (String id : recorded) {
            try {
                kits.add(KitId.of(id));
            } catch (IllegalArgumentException unusable) {
                log.debug("event=kit_claim_unusable player={} kit={}", player, id);
            }
        }
        kits.removeIf(kit -> beingReleased(player, kit));
        if (kits.isEmpty()) {
            waiting.remove(player);
        } else {
            waiting.put(player, kits);
        }
    }

    public void joined(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Set<KitId> kits = waiting.remove(who.uuid());
        if (kits != null) {
            for (KitId kit : new HashSet<>(kits)) {
                if (!beingReleased(who.uuid(), kit)) {
                    stamps.markClaimed(who, kit);
                }
            }
        }
        applyResets(who);
    }

    private void applyResets(PlayerRef who) {
        Set<String> kept = resetsAtJoin.remove(who.uuid());
        if (kept == null) {
            return;
        }
        if (kept.contains(PendingKitResets.ALL)) {
            stamps.resetAll(who);
            return;
        }
        for (String id : kept) {
            try {
                stamps.reset(who, KitId.of(id));
            } catch (IllegalArgumentException unusable) {
                log.debug("event=kit_reset_unusable player={} kit={}", who.uuid(), id);
            }
        }
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        waiting.remove(player);
        Set<String> kept = resetsAtJoin.remove(player);
        if (kept != null) {
            scheduler.async(() -> keep(player, kept));
        }
    }

    public void adopt(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        scheduler.async(() -> {
            load(who.uuid());
            scheduler.onEntity(who, () -> joined(who), () -> forget(who.uuid()));
        });
    }

    public void stamp(PlayerRef who, KitId kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        scheduler.onEntity(who, () -> stamps.markClaimed(who, kit));
    }

    private boolean beingReleased(UUID player, KitId kit) {
        return releasingAll.contains(player)
                || releasing.getOrDefault(player, Set.of()).contains(kit);
    }

    private static void drop(ConcurrentHashMap<UUID, Set<KitId>> held, UUID player, KitId kit) {
        held.computeIfPresent(player, (id, kits) -> {
            kits.remove(kit);
            return kits.isEmpty() ? null : kits;
        });
    }

    private void release(PlayerRef who, Runnable delete, Runnable released) {
        scheduler.async(() -> {
            try {
                delete.run();
                released.run();
            } catch (RuntimeException failure) {
                log.warn(
                        "event=kit_claim_reset_failed player={} reason={}; the kit stays reset until the server stops,"
                                + " then the database brings the claim back: run /kit reset again",
                        who.name(),
                        String.valueOf(failure.getMessage()));
            }
        });
    }
}
