package com.uxplima.uxmessentials.kits.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class KitEditor {

    private final KitRepository repository;
    private final Notifier notifier;

    public KitEditor(KitRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<KitDefinition, KitError> open(PlayerRef actor, KitId id) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(id, "id");
        Optional<KitDefinition> kit = repository.find(id);
        if (kit.isEmpty()) {
            notifier.send(actor, KitError.NOT_FOUND.messageKey(), Map.of("kit", id.value()));
            return Result.err(KitError.NOT_FOUND);
        }
        return Result.ok(kit.get());
    }

    public void opened(PlayerRef actor, KitId id) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(id, "id");
        notifier.send(actor, KitsMessageKey.KIT_EDIT_OPENED, Map.of("kit", id.value()));
    }

    public Result<Unit, KitError> redefine(PlayerRef actor, KitDefinition replacement) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(replacement, "replacement");
        if (!repository.exists(replacement.id())) {
            notifier.send(
                    actor,
                    KitError.NOT_FOUND.messageKey(),
                    Map.of("kit", replacement.id().value()));
            return Result.err(KitError.NOT_FOUND);
        }
        repository.save(replacement);
        notifier.send(
                actor,
                KitsMessageKey.KIT_EDIT_OPENED,
                Map.of("kit", replacement.id().value()));
        return Result.ok();
    }

    public Result<Unit, KitError> save(PlayerRef actor, KitDefinition replacement) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(replacement, "replacement");
        if (!repository.exists(replacement.id())) {
            notifier.send(
                    actor,
                    KitError.NOT_FOUND.messageKey(),
                    Map.of("kit", replacement.id().value()));
            return Result.err(KitError.NOT_FOUND);
        }
        repository.save(replacement);
        notifier.send(
                actor,
                KitsMessageKey.KIT_EDITOR_SAVED,
                Map.of("kit", replacement.id().value()));
        return Result.ok();
    }
}
