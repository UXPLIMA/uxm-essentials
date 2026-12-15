package com.uxplima.uxmessentials.kits.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class CreateKit {

    private final KitRepository repository;
    private final Notifier notifier;

    public CreateKit(KitRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, KitError> create(PlayerRef actor, KitDefinition definition) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(definition, "definition");
        if (repository.exists(definition.id())) {
            notifier.send(
                    actor,
                    KitError.ALREADY_EXISTS.messageKey(),
                    Map.of("kit", definition.id().value()));
            return Result.err(KitError.ALREADY_EXISTS);
        }
        repository.save(definition);
        notifier.send(
                actor, KitsMessageKey.KIT_CREATED, Map.of("kit", definition.id().value()));
        return Result.ok();
    }
}
