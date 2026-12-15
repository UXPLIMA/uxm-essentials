package com.uxplima.uxmessentials.migration.convert.litebans.map;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansRow;
import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansBanMapper {

    private final Function<UUID, Optional<String>> names;

    public LiteBansBanMapper(Function<UUID, Optional<String>> names) {
        this.names = Objects.requireNonNull(names, "names");
    }

    public Optional<ImportRecord> map(LiteBansRow row) {
        if (row.ipban()) {
            return ipBan(row);
        }
        return uuidBan(row);
    }

    private Optional<ImportRecord> uuidBan(LiteBansRow row) {
        Optional<PlayerRef> target = LiteBansActors.target(row, names);
        if (target.isEmpty()) {
            return Optional.empty();
        }
        Instant issuedAt = Instant.ofEpochMilli(row.time());
        Instant until = expiry(row, issuedAt);
        TempbanState ban = TempbanState.active(until, LiteBansActors.issuer(row), row.reason(), issuedAt);
        return Optional.of(new ImportRecord.BanRecord(target.get(), ban));
    }

    private Optional<ImportRecord> ipBan(LiteBansRow row) {
        if (row.ipbanWildcard() || row.ip().isEmpty()) {
            return Optional.empty();
        }
        Instant issuedAt = Instant.ofEpochMilli(row.time());
        Optional<Instant> until = row.isPermanent() ? Optional.empty() : Optional.of(Instant.ofEpochMilli(row.until()));
        Issuer issuer = LiteBansActors.issuer(row);
        IpBan ban = new IpBan(
                row.ip().orElseThrow(),
                until,
                row.reason(),
                LiteBansActors.target(row, names).map(PlayerRef::uuid),
                issuer,
                issuedAt);
        return Optional.of(new ImportRecord.IpBanRecord(ban));
    }

    private static Instant expiry(LiteBansRow row, Instant issuedAt) {
        return row.isPermanent() ? issuedAt.plus(Ban.PERMANENT_SPAN) : Instant.ofEpochMilli(row.until());
    }
}
