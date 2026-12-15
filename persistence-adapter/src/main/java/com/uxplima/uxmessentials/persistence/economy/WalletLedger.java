package com.uxplima.uxmessentials.persistence.economy;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record WalletLedger(WalletRepository repository, DebouncedWalletWriter writer, TransactionTelemetry telemetry) {

    public WalletLedger {
        Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(writer, "writer");
        Objects.requireNonNull(telemetry, "telemetry");
    }

    public void start() {
        writer.start();
        telemetry.start();
    }

    public void stop() {
        writer.stop();
        telemetry.stop();
    }
}
