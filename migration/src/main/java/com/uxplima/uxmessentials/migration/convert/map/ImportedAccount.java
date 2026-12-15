package com.uxplima.uxmessentials.migration.convert.map;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.domain.PlayerName;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ImportedAccount(UUID uuid, String name, Instant lastSeen) {

    private static final Pattern ACCOUNT_NAME = Pattern.compile("[.*+!~#$-]?[A-Za-z0-9_]{1,16}");

    public ImportedAccount {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lastSeen, "lastSeen");
        if (!isAccountName(name)) {
            throw new IllegalArgumentException("not a name an account plays under: " + name);
        }
    }

    public static Optional<ImportedAccount> of(UUID uuid, @Nullable String name, Instant lastSeen) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(lastSeen, "lastSeen");
        if (name == null) {
            return Optional.empty();
        }
        String stripped = name.strip();
        return isAccountName(stripped) ? Optional.of(new ImportedAccount(uuid, stripped, lastSeen)) : Optional.empty();
    }

    public static boolean isAccountName(String name) {
        Objects.requireNonNull(name, "name");
        return ACCOUNT_NAME.matcher(name).matches();
    }

    public PlayerName row() {
        return new PlayerName(uuid, name, lastSeen.toEpochMilli());
    }
}
