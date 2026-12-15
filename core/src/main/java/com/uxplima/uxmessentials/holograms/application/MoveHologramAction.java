package com.uxplima.uxmessentials.holograms.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramError;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class MoveHologramAction {

    private final HologramRepository repository;
    private final Notifier notifier;

    public MoveHologramAction(HologramRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, HologramError> move(PlayerRef actor, HologramName name, int index1Based, boolean up) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<Hologram> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, HologramError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.NOT_FOUND);
        }
        Hologram hologram = existing.get();
        int from = index1Based - 1;
        int to = up ? from - 1 : from + 1;
        int size = hologram.actions().size();
        if (from < 0 || from >= size || to < 0 || to >= size) {
            notifier.send(
                    actor,
                    HologramError.ACTION_INDEX_OUT_OF_RANGE.messageKey(),
                    Map.of("name", name.value(), "index", Integer.toString(index1Based)));
            return Result.err(HologramError.ACTION_INDEX_OUT_OF_RANGE);
        }
        repository.save(hologram.withActionMoved(from, to));
        notifier.send(
                actor,
                HologramsMessageKey.HOLOGRAM_ACTION_MOVED,
                Map.of("name", name.value(), "from", Integer.toString(index1Based), "to", Integer.toString(to + 1)));
        return Result.ok();
    }
}
