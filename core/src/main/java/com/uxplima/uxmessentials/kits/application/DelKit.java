package com.uxplima.uxmessentials.kits.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class DelKit {

    private final KitRepository repository;
    private final Notifier notifier;

    public DelKit(KitRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, KitError> delete(PlayerRef actor, KitId id) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(id, "id");
        if (!repository.exists(id)) {
            notifier.send(actor, KitError.NOT_FOUND.messageKey(), Map.of("kit", id.value()));
            return Result.err(KitError.NOT_FOUND);
        }
        repository.delete(id);
        notifier.send(actor, KitsMessageKey.KIT_DELETED, Map.of("kit", id.value()));
        return Result.ok();
    }
}
