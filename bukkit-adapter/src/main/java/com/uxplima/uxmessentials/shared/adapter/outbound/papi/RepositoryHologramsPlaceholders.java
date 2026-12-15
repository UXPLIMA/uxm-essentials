package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RepositoryHologramsPlaceholders implements HologramsPlaceholders {

    private final HologramRepository repository;

    public RepositoryHologramsPlaceholders(HologramRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public int count() {
        return repository.all().size();
    }
}
