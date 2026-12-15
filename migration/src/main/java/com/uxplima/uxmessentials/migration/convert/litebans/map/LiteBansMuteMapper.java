package com.uxplima.uxmessentials.migration.convert.litebans.map;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansRow;
import com.uxplima.uxmessentials.migration.convert.map.ImportedModeration;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationProfile;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansMuteMapper {

    private final Function<UUID, Optional<String>> names;

    public LiteBansMuteMapper(Function<UUID, Optional<String>> names) {
        this.names = Objects.requireNonNull(names, "names");
    }

    public Optional<ImportRecord> map(LiteBansRow row) {
        Optional<PlayerRef> target = LiteBansActors.target(row, names);
        if (target.isEmpty()) {
            return Optional.empty();
        }
        Instant issuedAt = Instant.ofEpochMilli(row.time());
        Issuer issuer = LiteBansActors.issuer(row);
        MuteState mute = row.isPermanent()
                ? MuteState.permanent(issuer, row.reason(), issuedAt)
                : MuteState.timed(Instant.ofEpochMilli(row.until()), issuer, row.reason(), issuedAt);
        ModerationProfile profile = ModerationProfile.clean(target.get()).withMute(mute);
        return Optional.of(new ImportRecord.ModerationRecord(new ImportedModeration(profile, true, false)));
    }
}
