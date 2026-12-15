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
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class RemoveHologramLine {

    private final HologramRepository repository;
    private final HologramView view;
    private final Notifier notifier;

    public RemoveHologramLine(HologramRepository repository, HologramView view, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, HologramError> remove(PlayerRef actor, HologramName name, int index) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<Hologram> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, HologramError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.NOT_FOUND);
        }
        Hologram hologram = existing.get();
        if (index < 0 || index >= hologram.lineCount()) {
            notifier.send(
                    actor,
                    HologramError.LINE_INDEX_OUT_OF_RANGE.messageKey(),
                    Map.of("name", name.value(), "index", Integer.toString(index + 1)));
            return Result.err(HologramError.LINE_INDEX_OUT_OF_RANGE);
        }
        if (hologram.lineCount() == 1) {
            notifier.send(actor, HologramError.WOULD_BE_EMPTY.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.WOULD_BE_EMPTY);
        }
        Hologram updated = hologram.withLineRemoved(index);
        repository.save(updated);
        view.render(updated);
        notifier.send(
                actor,
                HologramsMessageKey.HOLOGRAM_LINE_REMOVED,
                Map.of("name", name.value(), "index", Integer.toString(index + 1)));
        return Result.ok();
    }
}
