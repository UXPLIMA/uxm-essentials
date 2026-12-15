package com.uxplima.uxmessentials.trade.domain;

import java.util.Objects;

public record ExperienceTransfer(TradeSide payer, long points) {

    public ExperienceTransfer {
        Objects.requireNonNull(payer, "payer");
        if (points <= 0) {
            throw new IllegalArgumentException("experience points must be strictly positive: " + points);
        }
    }

    public TradeSide recipient() {
        return payer.other();
    }
}
