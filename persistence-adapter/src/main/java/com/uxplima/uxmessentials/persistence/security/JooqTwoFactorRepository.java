package com.uxplima.uxmessentials.persistence.security;

import static com.uxplima.uxmessentials.persistence.jooq.tables.Security_2fa.SECURITY_2FA;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PasswordHasher;
import com.uxplima.uxmessentials.playerwarps.domain.PasswordHash;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;

public final class JooqTwoFactorRepository extends JooqRepository implements TwoFactorRepository {

    private static final String PIN_HASH_DELIMITER = ":";

    private final PasswordHasher hasher;
    private final TotpSecretCipher cipher;
    private final Clock clock;

    public JooqTwoFactorRepository(DSLContext dsl, PasswordHasher hasher, TotpSecretCipher cipher, Clock clock) {
        super(dsl);
        this.hasher = Objects.requireNonNull(hasher, "hasher");
        this.cipher = Objects.requireNonNull(cipher, "cipher");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<TwoFactorRegistration> find(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return read(dsl -> dsl.selectFrom(SECURITY_2FA)
                .where(SECURITY_2FA.UUID.eq(playerId.toString()))
                .fetchOptional()
                .map(row -> toRegistration(playerId, row)));
    }

    @Override
    public void enableTotp(UUID playerId, TwoFactorSecret secret) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(secret, "secret");
        String encrypted = cipher.encrypt(secret.value());
        write(dsl -> {
            dsl.insertInto(SECURITY_2FA)
                    .set(SECURITY_2FA.UUID, playerId.toString())
                    .set(SECURITY_2FA.TOTP_SECRET_ENC, encrypted)
                    .set(SECURITY_2FA.ENROLLED_AT, clock.instant().toEpochMilli())
                    .onConflict(SECURITY_2FA.UUID)
                    .doUpdate()
                    .set(SECURITY_2FA.TOTP_SECRET_ENC, encrypted)
                    .execute();
            return null;
        });
    }

    @Override
    public void setPin(UUID playerId, String plaintextPin) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(plaintextPin, "plaintextPin");
        String serialized = serialize(hasher.hash(plaintextPin));
        write(dsl -> {
            dsl.insertInto(SECURITY_2FA)
                    .set(SECURITY_2FA.UUID, playerId.toString())
                    .set(SECURITY_2FA.PIN_HASH, serialized)
                    .set(SECURITY_2FA.ENROLLED_AT, clock.instant().toEpochMilli())
                    .onConflict(SECURITY_2FA.UUID)
                    .doUpdate()
                    .set(SECURITY_2FA.PIN_HASH, serialized)
                    .execute();
            return null;
        });
    }

    @Override
    public PinCheck pinCheck(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Optional<String> stored = read(dsl -> Optional.ofNullable(dsl.select(SECURITY_2FA.PIN_HASH)
                .from(SECURITY_2FA)
                .where(SECURITY_2FA.UUID.eq(playerId.toString()))
                .fetchOne(SECURITY_2FA.PIN_HASH)));
        if (stored.isEmpty()) {
            return PinCheck.NONE;
        }
        PasswordHash hash = deserialize(stored.get());
        java.util.Base64.Decoder decoder = java.util.Base64.getDecoder();
        var unusedSalt = decoder.decode(hash.salt());
        var unusedHash = decoder.decode(hash.hash());
        return candidate -> hasher.verify(Objects.requireNonNull(candidate, "candidate"), hash);
    }

    @Override
    public void clearTotp(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        clearColumn(playerId, SECURITY_2FA.TOTP_SECRET_ENC);
    }

    @Override
    public void clearPin(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        clearColumn(playerId, SECURITY_2FA.PIN_HASH);
    }

    @Override
    public void recordTotpStep(UUID playerId, long step) {
        Objects.requireNonNull(playerId, "playerId");
        write(dsl -> dsl.update(SECURITY_2FA)
                .set(SECURITY_2FA.LAST_TOTP_STEP, step)
                .where(SECURITY_2FA.UUID.eq(playerId.toString()))
                .and(SECURITY_2FA.LAST_TOTP_STEP.isNull().or(SECURITY_2FA.LAST_TOTP_STEP.lt(step)))
                .execute());
    }

    @Override
    public void delete(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        write(dsl -> dsl.deleteFrom(SECURITY_2FA)
                .where(SECURITY_2FA.UUID.eq(playerId.toString()))
                .execute());
    }

    private void clearColumn(UUID playerId, Field<String> column) {
        String id = playerId.toString();
        write(dsl -> {
            dsl.update(SECURITY_2FA)
                    .setNull(column)
                    .where(SECURITY_2FA.UUID.eq(id))
                    .execute();
            dsl.deleteFrom(SECURITY_2FA)
                    .where(SECURITY_2FA.UUID.eq(id))
                    .and(SECURITY_2FA.PIN_HASH.isNull())
                    .and(SECURITY_2FA.TOTP_SECRET_ENC.isNull())
                    .execute();
            return null;
        });
    }

    private TwoFactorRegistration toRegistration(UUID playerId, Record row) {
        String encrypted = row.get(SECURITY_2FA.TOTP_SECRET_ENC);
        TwoFactorSecret secret = encrypted == null ? null : new TwoFactorSecret(cipher.decrypt(encrypted));
        boolean pinSet = row.get(SECURITY_2FA.PIN_HASH) != null;
        Instant enrolledAt = Instant.ofEpochMilli(row.get(SECURITY_2FA.ENROLLED_AT));
        Long lastStep = row.get(SECURITY_2FA.LAST_TOTP_STEP);
        return new TwoFactorRegistration(playerId, secret, pinSet, enrolledAt, lastStep == null ? 0L : lastStep);
    }

    private static String serialize(PasswordHash hash) {
        return hash.algorithm() + PIN_HASH_DELIMITER + hash.salt() + PIN_HASH_DELIMITER + hash.hash();
    }

    private static PasswordHash deserialize(String serialized) {
        String[] parts = serialized.split(PIN_HASH_DELIMITER, 3);
        if (parts.length != 3) {
            throw new IllegalStateException("stored pin_hash is not in the expected algorithm:salt:hash form");
        }
        return new PasswordHash(parts[0], parts[1], parts[2]);
    }
}
