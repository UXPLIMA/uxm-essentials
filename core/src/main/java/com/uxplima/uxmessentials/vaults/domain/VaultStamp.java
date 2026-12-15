package com.uxplima.uxmessentials.vaults.domain;

import java.util.Objects;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public record VaultStamp(@Nullable String lineage, long version) {

    public static final VaultStamp UNRECORDED = new VaultStamp(null, 0L);

    public VaultStamp {
        if (version < 0) {
            throw new IllegalArgumentException("a vault version cannot be negative: " + version);
        }
    }

    public static VaultStamp newRow() {
        return new VaultStamp(UUID.randomUUID().toString(), 0L);
    }

    public boolean sameRow(VaultStamp other) {
        return Objects.equals(lineage, other.lineage);
    }

    public boolean before(VaultStamp other) {
        return sameRow(other) && version < other.version;
    }
}
