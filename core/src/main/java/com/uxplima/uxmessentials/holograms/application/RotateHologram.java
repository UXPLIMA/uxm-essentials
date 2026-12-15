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
import com.uxplima.uxmessentials.holograms.domain.Rotation;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class RotateHologram {

    private final HologramRepository repository;
    private final HologramView view;
    private final Notifier notifier;

    public RotateHologram(HologramRepository repository, HologramView view, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, HologramError> rotate(PlayerRef actor, HologramName name, Rotation rotation) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(rotation, "rotation");
        Optional<Hologram> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, HologramError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.NOT_FOUND);
        }
        Hologram rotated = existing.get().withRotation(rotation);
        repository.save(rotated);
        view.render(rotated);
        notifier.send(
                actor,
                HologramsMessageKey.HOLOGRAM_ROTATED,
                Map.of(
                        "name", name.value(),
                        "yaw", trim(rotation.yaw()),
                        "pitch", trim(rotation.pitch())));
        return Result.ok();
    }

    private static String trim(float degrees) {
        if (degrees == Math.rint(degrees)) {
            return Integer.toString((int) degrees);
        }
        return Float.toString(degrees);
    }
}
