package com.uxplima.uxmessentials.vaults.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.port.VaultAudit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LoggingVaultAudit implements VaultAudit {

    private final Logger audit;

    public LoggingVaultAudit(Logger audit) {
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public void adminOpened(PlayerRef actor, PlayerRef owner, UUID ownerUuid, int index) {
        audit.info(
                "event=vault_admin_open actor={} owner={} owner_name={} idx={}",
                actor.uuid(),
                ownerUuid,
                owner.name(),
                index);
    }

    @Override
    public void adminDeleted(PlayerRef actor, PlayerRef owner, UUID ownerUuid, int index) {
        audit.info(
                "event=vault_admin_delete actor={} owner={} owner_name={} idx={}",
                actor.uuid(),
                ownerUuid,
                owner.name(),
                index);
    }

    @Override
    public void purged(int count) {
        audit.info("event=vault_purge actor=system count={}", count);
    }
}
