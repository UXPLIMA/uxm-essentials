package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.EconomyWorthOverrides.ECONOMY_WORTH_OVERRIDES;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.Worth;
import com.uxplima.uxmessentials.economy.application.port.WorthOverrideStore;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.EconomyWorthOverridesRecord;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import org.jooq.DSLContext;

public final class JooqWorthOverrideStore extends JooqRepository implements WorthOverrideStore {

    public JooqWorthOverrideStore(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public void set(String material, BigDecimal price, String currencyId) {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currencyId, "currencyId");
        long savedAt = System.currentTimeMillis();
        write(dsl -> {
            upsert(dsl, material, price, currencyId, savedAt);
            return null;
        });
    }

    @Override
    public Optional<Worth> find(String material) {
        Objects.requireNonNull(material, "material");
        String key = WorthOverrideRows.normalise(material);
        return read(dsl -> dsl.select(ECONOMY_WORTH_OVERRIDES.PRICE, ECONOMY_WORTH_OVERRIDES.CURRENCY)
                .from(ECONOMY_WORTH_OVERRIDES)
                .where(ECONOMY_WORTH_OVERRIDES.MATERIAL.eq(key))
                .fetchOptional(WorthOverrideRows::toWorth));
    }

    @Override
    public boolean exists(String material) {
        Objects.requireNonNull(material, "material");
        String key = WorthOverrideRows.normalise(material);
        return read(dsl -> dsl.fetchExists(ECONOMY_WORTH_OVERRIDES, ECONOMY_WORTH_OVERRIDES.MATERIAL.eq(key)));
    }

    @Override
    public boolean remove(String material) {
        Objects.requireNonNull(material, "material");
        String key = WorthOverrideRows.normalise(material);
        return write(dsl -> dsl.deleteFrom(ECONOMY_WORTH_OVERRIDES)
                        .where(ECONOMY_WORTH_OVERRIDES.MATERIAL.eq(key))
                        .execute()
                > 0);
    }

    private static void upsert(DSLContext dsl, String material, BigDecimal price, String currencyId, long savedAt) {
        EconomyWorthOverridesRecord record = dsl.newRecord(ECONOMY_WORTH_OVERRIDES);
        WorthOverrideRows.apply(record, material, price, currencyId, savedAt);
        dsl.insertInto(ECONOMY_WORTH_OVERRIDES)
                .set(record)
                .onConflict(ECONOMY_WORTH_OVERRIDES.MATERIAL)
                .doUpdate()
                .set(ECONOMY_WORTH_OVERRIDES.PRICE, record.getPrice())
                .set(ECONOMY_WORTH_OVERRIDES.CURRENCY, record.getCurrency())
                .set(ECONOMY_WORTH_OVERRIDES.UPDATED_AT, record.getUpdatedAt())
                .execute();
    }
}
