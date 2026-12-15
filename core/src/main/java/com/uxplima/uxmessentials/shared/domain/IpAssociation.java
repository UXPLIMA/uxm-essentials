package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;
import java.util.UUID;

public record IpAssociation(UUID account, String ipToken) {

    public IpAssociation {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(ipToken, "ipToken");
        if (ipToken.isBlank()) {
            throw new IllegalArgumentException("ipToken must not be blank");
        }
    }
}
