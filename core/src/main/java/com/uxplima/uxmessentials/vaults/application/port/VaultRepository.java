package com.uxplima.uxmessentials.vaults.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.VaultSummary;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;
import com.uxplima.uxmessentials.vaults.domain.VaultStamp;
import org.jspecify.annotations.Nullable;

public interface VaultRepository {

    Optional<Vault> find(VaultId id);

    List<Integer> ownedIndices(PlayerRef owner);

    List<VaultSummary> summaries(PlayerRef owner);

    int count(PlayerRef owner);

    VaultStamp save(Vault vault, String writer);

    Optional<VaultStamp> writeContents(Vault vault, String writer, @Nullable VaultStamp onlyAt);

    Optional<LastWrite> lastWrite(VaultId id);

    record LastWrite(VaultStamp stamp, @Nullable String writer) {

        public LastWrite {
            Objects.requireNonNull(stamp, "stamp");
        }
    }

    boolean update(Vault vault, Columns columns);

    enum Columns {
        PRESENTATION,
        SIZE
    }

    boolean create(Vault vault);

    boolean delete(VaultId id, Optional<VaultPayment> expected);

    int deleteUntouchedBefore(Instant cutoff);
}
