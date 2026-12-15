package com.uxplima.uxmessentials.migration.convert.litebans.map;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansRow;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LiteBansActors {

    private static final String CONSOLE = "CONSOLE";
    private static final String SOURCE_NAME = "LiteBans";

    private LiteBansActors() {}

    static Optional<PlayerRef> target(LiteBansRow row, Function<UUID, Optional<String>> names) {
        return parseUuid(row.uuid())
                .map(uuid -> new PlayerRef(uuid, names.apply(uuid).orElse(SOURCE_NAME)));
    }

    static Issuer issuer(LiteBansRow row) {
        String name = row.bannedByName().filter(n -> !n.isBlank()).orElse(SOURCE_NAME);
        if (CONSOLE.equalsIgnoreCase(row.bannedByUuid().strip())) {
            return Issuer.console(name);
        }
        Optional<UUID> uuid = parseUuid(row.bannedByUuid());
        return uuid.<Issuer>map(id -> Issuer.stored(Optional.of(id), name)).orElseGet(() -> Issuer.console(name));
    }

    static Optional<UUID> parseUuid(String raw) {
        String value = raw.strip();
        if (value.isEmpty() || value.startsWith("#")) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
