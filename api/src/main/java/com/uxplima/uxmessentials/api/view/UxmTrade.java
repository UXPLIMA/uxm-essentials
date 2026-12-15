package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.UUID;

public record UxmTrade(
        UUID id,
        UUID initiatorId,
        String initiatorName,
        UUID partnerId,
        String partnerName,
        boolean initiatorConfirmed,
        boolean partnerConfirmed) {

    public UxmTrade {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(initiatorId, "initiatorId");
        Objects.requireNonNull(initiatorName, "initiatorName");
        Objects.requireNonNull(partnerId, "partnerId");
        Objects.requireNonNull(partnerName, "partnerName");
    }

    public boolean bothConfirmed() {
        return initiatorConfirmed && partnerConfirmed;
    }
}
