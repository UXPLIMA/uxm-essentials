package com.uxplima.uxmessentials.persistence.security;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.playerwarps.Pbkdf2PasswordHasher;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TwoFactorRepositories {

    private TwoFactorRepositories() {}

    public static TwoFactorRepository jooq(Persistence persistence, Path keyFile) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(keyFile, "keyFile");
        TotpSecretCipher cipher = new TotpSecretCipher(SecurityKeyFile.loadOrCreate(keyFile));
        return new JooqTwoFactorRepository(persistence.dsl(), new Pbkdf2PasswordHasher(), cipher, Clock.systemUTC());
    }
}
