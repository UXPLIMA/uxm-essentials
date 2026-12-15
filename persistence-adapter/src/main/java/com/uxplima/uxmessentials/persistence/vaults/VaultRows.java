package com.uxplima.uxmessentials.persistence.vaults;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.jooq.tables.Vaults;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.VaultsRecord;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;
import com.uxplima.uxmessentials.vaults.domain.VaultSize;
import com.uxplima.uxmessentials.vaults.domain.VaultStamp;
import org.jooq.Record;
import org.jspecify.annotations.Nullable;

final class VaultRows {

    private static final int PAID_SCALE = 4;

    private VaultRows() {}

    static Vault toVault(Record row) {
        Vaults vaults = Vaults.VAULTS;
        VaultId id = new VaultId(UUID.fromString(row.get(vaults.OWNER)), row.get(vaults.IDX));
        VaultSize size = new VaultSize(row.get(vaults.SIZE));
        VaultContents contents = decode(row.get(vaults.CONTENTS));
        Instant lastTouched = Instant.ofEpochMilli(row.get(vaults.LAST_TOUCHED));
        return Vault.of(
                id,
                size,
                contents,
                row.get(vaults.DISPLAY_NAME),
                row.get(vaults.ICON),
                lastTouched,
                payment(row.get(vaults.PAID_AMOUNT), row.get(vaults.PAID_CURRENCY)),
                new VaultStamp(row.get(vaults.LINEAGE), row.get(vaults.VERSION)));
    }

    static String lineageOf(Vault vault) {
        String lineage = vault.stamp().lineage();
        return lineage != null ? lineage : UUID.randomUUID().toString();
    }

    static void apply(VaultsRecord record, Vault vault) {
        record.setOwner(vault.owner().toString())
                .setIdx(vault.index())
                .setSize((short) vault.size().rows())
                .setLastTouched(vault.lastTouched().toEpochMilli())
                .setContents(encode(vault.contents()))
                .setDisplayName(vault.displayName())
                .setIcon(vault.iconMaterial());
    }

    static void applyPayment(VaultsRecord record, Vault vault) {
        BigDecimal amount = vault.paid().map(VaultRows::storedAmount).orElse(null);
        record.setPaidAmount(amount)
                .setPaidCurrency(
                        amount == null ? null : vault.paid().orElseThrow().currencyId());
    }

    static @Nullable BigDecimal storedAmount(VaultPayment paid) {
        BigDecimal stored = paid.amount().setScale(PAID_SCALE, RoundingMode.DOWN);
        return stored.signum() > 0 ? stored : null;
    }

    static @Nullable VaultPayment payment(@Nullable BigDecimal amount, @Nullable String currency) {
        if (amount == null || amount.signum() <= 0 || currency == null || currency.isBlank()) {
            return null;
        }
        return new VaultPayment(amount, currency);
    }

    static @Nullable String encode(VaultContents contents) {
        return contents.payload().map(Base64.getEncoder()::encodeToString).orElse(null);
    }

    static VaultContents decode(@Nullable String cell) {
        if (cell == null || cell.isBlank()) {
            return VaultContents.empty();
        }
        return VaultContents.of(Base64.getDecoder().decode(cell));
    }
}
