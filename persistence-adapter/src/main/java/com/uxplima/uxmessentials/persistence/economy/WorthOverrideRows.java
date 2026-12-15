package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.EconomyWorthOverrides.ECONOMY_WORTH_OVERRIDES;

import java.math.BigDecimal;
import java.util.Locale;

import com.uxplima.uxmessentials.economy.application.Worth;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.EconomyWorthOverridesRecord;
import org.jooq.Record;

final class WorthOverrideRows {

    private WorthOverrideRows() {}

    static String normalise(String material) {
        return material.toLowerCase(Locale.ROOT);
    }

    static Worth toWorth(Record row) {
        return Worth.of(row.get(ECONOMY_WORTH_OVERRIDES.PRICE), row.get(ECONOMY_WORTH_OVERRIDES.CURRENCY));
    }

    static void apply(
            EconomyWorthOverridesRecord record,
            String material,
            BigDecimal price,
            String currencyId,
            long savedAtEpochMillis) {
        record.setMaterial(normalise(material))
                .setPrice(price)
                .setCurrency(currencyId)
                .setUpdatedAt(savedAtEpochMillis);
    }
}
