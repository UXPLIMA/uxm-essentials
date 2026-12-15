package com.uxplima.uxmessentials.vaults.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowOutcome;
import com.uxplima.uxmessentials.vaults.application.VaultOpenFee;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class FeeOutcome {

    private FeeOutcome() {}

    static WindowOutcome of(VaultOpenFee fee, Runnable shown, Runnable refused, Consumer<BooleanSupplier> refund) {
        Objects.requireNonNull(fee, "fee");
        Objects.requireNonNull(shown, "shown");
        Objects.requireNonNull(refused, "refused");
        Objects.requireNonNull(refund, "refund");
        return new WindowOutcome(
                () -> {
                    if (fee.spend()) {
                        shown.run();
                    }
                },
                () -> {
                    fee.giveBack().ifPresent(refund);
                    refused.run();
                },
                fee::givenBack);
    }
}
