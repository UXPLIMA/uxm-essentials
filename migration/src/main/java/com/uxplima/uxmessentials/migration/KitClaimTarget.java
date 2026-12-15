package com.uxplima.uxmessentials.migration;

import java.time.Instant;
import java.util.Set;

import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface KitClaimTarget {

    Set<KitId> claimed(PlayerRef player);

    boolean record(PlayerRef player, KitId kit, Instant claimedAt);
}
