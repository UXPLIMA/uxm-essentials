package com.uxplima.uxmessentials.persistence.security;

import static com.uxplima.uxmessentials.persistence.jooq.tables.SecurityTrusted.SECURITY_TRUSTED;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.security.application.port.TrustStore;
import org.jooq.DSLContext;

public final class JooqTrustStore extends JooqRepository implements TrustStore {

    public JooqTrustStore(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public boolean isTrusted(UUID playerId, String ipHash, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(ipHash, "ipHash");
        Objects.requireNonNull(now, "now");
        return read(dsl -> dsl.fetchExists(dsl.selectOne()
                .from(SECURITY_TRUSTED)
                .where(SECURITY_TRUSTED.UUID.eq(playerId.toString()))
                .and(SECURITY_TRUSTED.IP_HASH.eq(ipHash))
                .and(SECURITY_TRUSTED.UNTIL.gt(now.toEpochMilli()))));
    }

    @Override
    public void trust(UUID playerId, String ipHash, Instant until) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(ipHash, "ipHash");
        Objects.requireNonNull(until, "until");
        long expiry = until.toEpochMilli();
        write(dsl -> {
            dsl.insertInto(SECURITY_TRUSTED)
                    .set(SECURITY_TRUSTED.UUID, playerId.toString())
                    .set(SECURITY_TRUSTED.IP_HASH, ipHash)
                    .set(SECURITY_TRUSTED.UNTIL, expiry)
                    .onConflict(SECURITY_TRUSTED.UUID, SECURITY_TRUSTED.IP_HASH)
                    .doUpdate()
                    .set(SECURITY_TRUSTED.UNTIL, expiry)
                    .execute();
            return null;
        });
    }

    @Override
    public void revoke(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        write(dsl -> dsl.deleteFrom(SECURITY_TRUSTED)
                .where(SECURITY_TRUSTED.UUID.eq(playerId.toString()))
                .execute());
    }
}
