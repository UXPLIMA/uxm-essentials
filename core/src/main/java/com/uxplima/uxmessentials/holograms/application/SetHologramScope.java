package com.uxplima.uxmessentials.holograms.application;

import java.util.ArrayList;
import java.util.List;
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
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.Nullable;

public final class SetHologramScope {

    public static final String CLEAR = "clear";

    private final HologramRepository repository;
    private final HologramView view;
    private final Notifier notifier;
    private final LocalServer local;

    public SetHologramScope(HologramRepository repository, HologramView view, Notifier notifier, LocalServer local) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.local = Objects.requireNonNull(local, "local");
    }

    public Result<Unit, HologramError> set(PlayerRef actor, HologramName name, String written) {
        Objects.requireNonNull(written, "written");
        if (written.strip().equalsIgnoreCase(CLEAR)) {
            return set(actor, name, (ServerScope) null);
        }
        Optional<ServerScope> scope = local.parse(written);
        if (scope.isEmpty()) {
            notifier.send(actor, HologramError.INVALID_SCOPE.messageKey(), Map.of("scope", written));
            return Result.err(HologramError.INVALID_SCOPE);
        }
        return set(actor, name, scope.get());
    }

    public List<String> suggestions() {
        List<String> words = new ArrayList<>();
        words.add(CLEAR);
        words.addAll(local.suggestions());
        return List.copyOf(words);
    }

    public Result<Unit, HologramError> set(PlayerRef actor, HologramName name, @Nullable ServerScope scope) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<Hologram> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, HologramError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(HologramError.NOT_FOUND);
        }
        Hologram updated = existing.get().withScope(scope);
        repository.save(updated);
        view.render(updated);
        if (scope == null) {
            notifier.send(actor, HologramsMessageKey.HOLOGRAM_SCOPE_CLEARED, Map.of("name", name.value()));
        } else {
            notifier.send(
                    actor,
                    HologramsMessageKey.HOLOGRAM_SCOPE_SET,
                    Map.of("name", name.value(), "scope", scope.value()));
        }
        return Result.ok();
    }
}
