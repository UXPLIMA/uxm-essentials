package com.uxplima.uxmessentials.shared.application.hop;

import java.util.Objects;

public record HopSettlement(String payee) {

    public HopSettlement {
        Objects.requireNonNull(payee, "payee");
        if (payee.isBlank()) {
            throw new IllegalArgumentException("a settlement needs a payee");
        }
    }
}
