package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.EconomyActiveBanknotes.ECONOMY_ACTIVE_BANKNOTES;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.application.port.BanknoteStore;
import com.uxplima.uxmessentials.economy.domain.Banknote;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqBanknoteStore extends JooqRepository implements BanknoteStore {

    public JooqBanknoteStore(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public void register(Banknote banknote) {
        Objects.requireNonNull(banknote, "banknote");
        write(dsl -> {
            dsl.insertInto(ECONOMY_ACTIVE_BANKNOTES)
                    .set(ECONOMY_ACTIVE_BANKNOTES.TOKEN, banknote.token().toString())
                    .set(ECONOMY_ACTIVE_BANKNOTES.AMOUNT, banknote.money().amount())
                    .set(
                            ECONOMY_ACTIVE_BANKNOTES.CURRENCY,
                            banknote.money().currency().id().value())
                    .set(ECONOMY_ACTIVE_BANKNOTES.CREATED_AT, banknote.createdAt())
                    .execute();
            return null;
        });
    }

    @Override
    public boolean redeem(UUID token) {
        Objects.requireNonNull(token, "token");
        return write(dsl -> dsl.deleteFrom(ECONOMY_ACTIVE_BANKNOTES)
                        .where(ECONOMY_ACTIVE_BANKNOTES.TOKEN.eq(token.toString()))
                        .execute()
                > 0);
    }
}
