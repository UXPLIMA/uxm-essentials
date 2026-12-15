package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.VillagersPlaceholders;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FollowVillagersPlaceholders implements VillagersPlaceholders {

    private final VillagerFollowService follows;

    public FollowVillagersPlaceholders(VillagerFollowService follows) {
        this.follows = Objects.requireNonNull(follows, "follows");
    }

    @Override
    public int following(PlayerRef who) {
        return follows.followingCount(Objects.requireNonNull(who, "who").uuid());
    }
}
