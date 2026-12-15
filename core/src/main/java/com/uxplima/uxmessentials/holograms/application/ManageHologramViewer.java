package com.uxplima.uxmessentials.holograms.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.holograms.domain.HologramError;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class ManageHologramViewer {

    private final HologramRepository repository;
    private final HologramView view;
    private final Notifier notifier;

    public ManageHologramViewer(HologramRepository repository, HologramView view, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, HologramError> show(PlayerRef actor, HologramName name, PlayerRef target) {
        return mutate(actor, name, target, true);
    }

    public Result<Unit, HologramError> hide(PlayerRef actor, HologramName name, PlayerRef target) {
        return mutate(actor, name, target, false);
    }

    private Result<Unit, HologramError> mutate(PlayerRef actor, HologramName name, PlayerRef target, boolean show) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(target, "target");
        if (!repository.exists(name)) {
            notifier.send(actor, HologramError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.NOT_FOUND);
        }
        boolean alreadyInSet = repository.manualViewers(name).contains(target.uuid());
        if (show) {
            return applyShow(actor, name, target, alreadyInSet);
        }
        return applyHide(actor, name, target, alreadyInSet);
    }

    private Result<Unit, HologramError> applyShow(
            PlayerRef actor, HologramName name, PlayerRef target, boolean alreadyShown) {
        if (alreadyShown) {
            notifier.send(actor, HologramsMessageKey.HOLOGRAM_ALREADY_SHOWN, placeholders(name, target));
            return Result.ok();
        }
        repository.showTo(name, target.uuid());
        view.applyManualViewer(name, target.uuid(), true);
        notifier.send(actor, HologramsMessageKey.HOLOGRAM_SHOWN_TO, placeholders(name, target));
        return Result.ok();
    }

    private Result<Unit, HologramError> applyHide(
            PlayerRef actor, HologramName name, PlayerRef target, boolean wasShown) {
        if (!wasShown) {
            notifier.send(actor, HologramsMessageKey.HOLOGRAM_NOT_SHOWN, placeholders(name, target));
            return Result.ok();
        }
        repository.hideFrom(name, target.uuid());
        view.applyManualViewer(name, target.uuid(), false);
        notifier.send(actor, HologramsMessageKey.HOLOGRAM_HIDDEN_FROM, placeholders(name, target));
        return Result.ok();
    }

    private static Map<String, String> placeholders(HologramName name, PlayerRef target) {
        return Map.of("name", name.value(), "player", target.name());
    }
}
