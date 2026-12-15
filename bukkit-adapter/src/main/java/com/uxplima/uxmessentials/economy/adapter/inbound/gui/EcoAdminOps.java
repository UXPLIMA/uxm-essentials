package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.EcoAdmin;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SweepScope;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EcoAdminOps {

    public enum Verb {
        GIVE,
        TAKE,
        SET
    }

    private final EcoAdmin ecoAdmin;

    public EcoAdminOps(EcoAdmin ecoAdmin) {
        this.ecoAdmin = Objects.requireNonNull(ecoAdmin, "ecoAdmin");
    }

    public void dispatch(Verb verb, PlayerRef actor, PlayerRef target, Money amount) {
        Objects.requireNonNull(verb, "verb");
        switch (verb) {
            case GIVE -> ecoAdmin.give(actor, target, amount);
            case TAKE -> ecoAdmin.take(actor, target, amount);
            case SET -> ecoAdmin.set(actor, target, amount);
        }
    }

    public void reset(PlayerRef actor, PlayerRef target, Currency currency) {
        ecoAdmin.reset(actor, target, currency);
    }

    public void giveAll(PlayerRef actor, Money amount) {
        ecoAdmin.giveAll(actor, amount, SweepScope.PLAYERS);
    }

    public void resetAll(PlayerRef actor, Currency currency) {
        ecoAdmin.resetAll(actor, currency, SweepScope.PLAYERS);
    }
}
