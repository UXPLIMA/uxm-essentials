package com.uxplima.uxmessentials.kits.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.kits.application.port.KitClaimStore;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class KitReset {

    private final KitRepository repository;
    private final KitClaimStore claims;
    private final Notifier notifier;

    public KitReset(KitRepository repository, KitClaimStore claims, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, KitError> resetAll(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        claims.resetAll(target);
        notifier.send(actor, KitsMessageKey.KIT_RESET_ALL, Map.of("player", target.name()));
        return Result.ok();
    }

    public Result<Unit, KitError> reset(PlayerRef actor, PlayerRef target, KitId id) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(id, "id");
        Optional<?> kit = repository.find(id);
        if (kit.isEmpty()) {
            notifier.send(actor, KitError.NOT_FOUND.messageKey(), Map.of("kit", id.value()));
            return Result.err(KitError.NOT_FOUND);
        }
        claims.reset(target, id);
        notifier.send(actor, KitsMessageKey.KIT_RESET, Map.of("player", target.name(), "kit", id.value()));
        return Result.ok();
    }
}
