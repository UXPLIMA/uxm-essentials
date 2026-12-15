package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.SeenVisibility;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishRecords;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.StoredVanish;
import com.uxplima.uxmessentials.vanish.domain.VanishLevels;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishSeenVisibility implements SeenVisibility {

    private final VanishStore local;
    private final VanishRecords records;
    private final VanishLevelResolver levels;

    public VanishSeenVisibility(VanishStore local, VanishRecords records, VanishLevelResolver levels) {
        this.local = Objects.requireNonNull(local, "local");
        this.records = Objects.requireNonNull(records, "records");
        this.levels = Objects.requireNonNull(levels, "levels");
    }

    @Override
    public int seeLevel(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return viewer.isSystem() ? SEES_EVERYONE : levels.seeLevel(viewer);
    }

    @Override
    public boolean isHiddenHere(PlayerRef viewer, int viewerSeeLevel, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        return !local.snapshot().canSee(viewer.uuid(), target.uuid(), viewerSeeLevel);
    }

    @Override
    public boolean isHiddenElsewhere(int viewerSeeLevel, PlayerRef target) {
        Objects.requireNonNull(target, "target");
        return records.find(target.uuid())
                .filter(StoredVanish::vanished)
                .map(StoredVanish::levelOrDefault)
                .filter(level -> !VanishLevels.sees(viewerSeeLevel, level))
                .isPresent();
    }
}
