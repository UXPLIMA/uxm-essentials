package com.uxplima.uxmessentials.economy.domain;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.event.WalletRejected;

public record Rejection(EconomyError error, WalletRejected event) {

    public Rejection {
        Objects.requireNonNull(error, "error");
        Objects.requireNonNull(event, "event");
        if (error != event.reason()) {
            throw new IllegalArgumentException("rejection error and event reason must agree");
        }
    }
}
