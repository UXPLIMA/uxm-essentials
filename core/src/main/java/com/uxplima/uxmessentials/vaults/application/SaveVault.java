package com.uxplima.uxmessentials.vaults.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import com.uxplima.uxmessentials.vaults.domain.VaultStamp;
import org.jspecify.annotations.Nullable;

public final class SaveVault {

    private final VaultRepository repository;
    private final DomainEventPublisher events;

    public SaveVault(VaultRepository repository, DomainEventPublisher events) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.events = Objects.requireNonNull(events, "events");
    }

    public Optional<VaultStamp> save(
            PlayerRef owner,
            Vault vault,
            VaultContents newContents,
            Instant at,
            String writer,
            @Nullable VaultStamp onlyAt) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(vault, "vault");
        Objects.requireNonNull(newContents, "newContents");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(writer, "writer");
        Vault.Change change = vault.withContents(owner, newContents, at);
        Optional<VaultStamp> written = repository.writeContents(change.result(), writer, onlyAt);
        if (written.isPresent()) {
            events.publish(change.event());
        }
        return written;
    }

    public VaultStamp keep(PlayerRef owner, Vault vault, VaultContents newContents, Instant at, String writer) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(vault, "vault");
        Objects.requireNonNull(newContents, "newContents");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(writer, "writer");
        Vault.Change change = vault.withContents(owner, newContents, at);
        VaultStamp written = repository.save(change.result(), writer);
        events.publish(change.event());
        return written;
    }
}
