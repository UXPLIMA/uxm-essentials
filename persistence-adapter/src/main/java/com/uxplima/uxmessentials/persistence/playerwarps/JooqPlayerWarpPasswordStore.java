package com.uxplima.uxmessentials.persistence.playerwarps;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarps.PLAYER_WARPS;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PasswordHasher;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpPasswordStore;
import com.uxplima.uxmessentials.playerwarps.domain.PasswordHash;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqPlayerWarpPasswordStore extends JooqRepository implements PlayerWarpPasswordStore {

    private final PasswordHasher hasher;

    public JooqPlayerWarpPasswordStore(DSLContext dsl, PasswordHasher hasher) {
        super(dsl);
        this.hasher = Objects.requireNonNull(hasher, "hasher");
    }

    @Override
    public void set(PlayerWarpId warp, String plaintext) {
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(plaintext, "plaintext");
        PasswordHash hash = hasher.hash(plaintext);
        write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.PASSWORD_ALGORITHM, hash.algorithm())
                .set(PLAYER_WARPS.PASSWORD_SALT, hash.salt())
                .set(PLAYER_WARPS.PASSWORD_HASH, hash.hash())
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .execute());
    }

    @Override
    public void clear(PlayerWarpId warp) {
        Objects.requireNonNull(warp, "warp");
        write(dsl -> dsl.update(PLAYER_WARPS)
                .setNull(PLAYER_WARPS.PASSWORD_ALGORITHM)
                .setNull(PLAYER_WARPS.PASSWORD_SALT)
                .setNull(PLAYER_WARPS.PASSWORD_HASH)
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .execute());
    }

    @Override
    public boolean matches(PlayerWarpId warp, String plaintext) {
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(plaintext, "plaintext");
        Optional<PasswordHash> stored = read(dsl -> dsl.select(
                        PLAYER_WARPS.PASSWORD_ALGORITHM, PLAYER_WARPS.PASSWORD_SALT, PLAYER_WARPS.PASSWORD_HASH)
                .from(PLAYER_WARPS)
                .where(PLAYER_WARPS.ID.eq(warp.value()))
                .fetchOptional()
                .flatMap(JooqPlayerWarpPasswordStore::toPasswordHash));
        return stored.map(hash -> hasher.verify(plaintext, hash)).orElse(false);
    }

    private static Optional<PasswordHash> toPasswordHash(Record row) {
        String algorithm = row.get(PLAYER_WARPS.PASSWORD_ALGORITHM);
        if (algorithm == null) {
            return Optional.empty();
        }
        return Optional.of(
                new PasswordHash(algorithm, row.get(PLAYER_WARPS.PASSWORD_SALT), row.get(PLAYER_WARPS.PASSWORD_HASH)));
    }
}
