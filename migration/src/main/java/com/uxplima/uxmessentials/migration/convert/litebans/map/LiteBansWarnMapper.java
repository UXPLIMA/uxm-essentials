package com.uxplima.uxmessentials.migration.convert.litebans.map;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansRow;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansWarnMapper {

    private final Function<UUID, Optional<String>> names;

    public LiteBansWarnMapper(Function<UUID, Optional<String>> names) {
        this.names = Objects.requireNonNull(names, "names");
    }

    public Optional<ImportRecord> map(LiteBansRow row) {
        Optional<PlayerRef> target = LiteBansActors.target(row, names);
        if (target.isEmpty()) {
            return Optional.empty();
        }
        Instant issuedAt = Instant.ofEpochMilli(row.time());
        Issuer issuer = LiteBansActors.issuer(row);
        Warn warn = row.isPermanent()
                ? Warn.standing(issuer, row.reason(), issuedAt)
                : Warn.timed(issuer, row.reason(), issuedAt, Instant.ofEpochMilli(row.until()));
        return Optional.of(new ImportRecord.WarnRecord(target.get(), warn));
    }
}
