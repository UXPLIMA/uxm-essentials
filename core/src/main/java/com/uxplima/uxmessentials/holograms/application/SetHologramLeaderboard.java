package com.uxplima.uxmessentials.holograms.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramError;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.holograms.domain.LeaderboardSpec;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.Nullable;

public final class SetHologramLeaderboard {

    public static final int DEFAULT_REFRESH_TICKS = 200;

    private final HologramRepository repository;
    private final HologramView view;
    private final Notifier notifier;

    public SetHologramLeaderboard(HologramRepository repository, HologramView view, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, HologramError> set(PlayerRef actor, HologramName name, @Nullable LeaderboardSpec spec) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<Hologram> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, HologramError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.NOT_FOUND);
        }
        Hologram updated = existing.get().withLeaderboard(spec);
        HologramsMessageKey key;
        if (spec == null) {
            key = HologramsMessageKey.HOLOGRAM_LEADERBOARD_CLEARED;
        } else {
            if (!updated.refreshes()) {
                updated = updated.withRefreshIntervalTicks(DEFAULT_REFRESH_TICKS);
            }
            key = HologramsMessageKey.HOLOGRAM_LEADERBOARD_SET;
        }
        repository.save(updated);
        view.render(updated);
        notifier.send(actor, key, Map.of("name", name.value()));
        return Result.ok();
    }
}
