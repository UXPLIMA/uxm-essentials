package com.uxplima.uxmessentials.migration.adapter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.kits.application.LocalKitClaims;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.migration.KitClaimTarget;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LedgerKitClaimTarget implements KitClaimTarget {

    private final PlayerClaimLedger ledger;
    private final Optional<LocalKitClaims> local;

    LedgerKitClaimTarget(PlayerClaimLedger ledger, Optional<LocalKitClaims> local) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.local = Objects.requireNonNull(local, "local");
    }

    @Override
    public Set<KitId> claimed(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        Set<KitId> kits = new HashSet<>();
        for (String id : ledger.kits(player.uuid())) {
            try {
                kits.add(KitId.of(id));
            } catch (IllegalArgumentException unusable) {
                // ignored
            }
        }
        return kits;
    }

    @Override
    public boolean record(PlayerRef player, KitId kit, Instant claimedAt) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kit, "kit");
        Objects.requireNonNull(claimedAt, "claimedAt");
        boolean landed = ledger.claimKit(player.uuid(), kit.value(), claimedAt.toEpochMilli());
        if (landed) {
            local.ifPresent(claims -> claims.stamp(player, kit));
        }
        return landed;
    }
}
