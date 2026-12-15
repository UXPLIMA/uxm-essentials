package com.uxplima.uxmessentials.vaults.application;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;

public final class VaultOpenFee {

    private enum State {
        PENDING,
        SPENT,
        GIVEN_BACK
    }

    private final Optional<VaultPayment> taken;
    private final BooleanSupplier deposit;
    private final AtomicReference<State> state = new AtomicReference<>(State.PENDING);

    VaultOpenFee(VaultCharge charge, PlayerRef payer, Optional<VaultPayment> taken) {
        Objects.requireNonNull(charge, "charge");
        Objects.requireNonNull(payer, "payer");
        this.taken = Objects.requireNonNull(taken, "taken");
        this.deposit = () -> charge.giveBack(payer, taken);
    }

    private VaultOpenFee() {
        this.taken = Optional.empty();
        this.deposit = () -> true;
    }

    public static VaultOpenFee free() {
        return new VaultOpenFee();
    }

    public Optional<VaultPayment> taken() {
        return taken;
    }

    public boolean spend() {
        return state.compareAndSet(State.PENDING, State.SPENT);
    }

    public Optional<BooleanSupplier> giveBack() {
        return state.compareAndSet(State.PENDING, State.GIVEN_BACK) ? Optional.of(deposit) : Optional.empty();
    }

    public boolean givenBack() {
        return state.get() == State.GIVEN_BACK;
    }
}
