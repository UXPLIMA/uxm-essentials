package com.uxplima.uxmessentials.persistence.moderation;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.SanctionAction;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.ModerationSanctionHistoryRecord;
import org.jspecify.annotations.Nullable;

final class SanctionHistoryRows {

    private SanctionHistoryRows() {}

    static SanctionHistoryEntry toEntry(ModerationSanctionHistoryRecord row) {
        return new SanctionHistoryEntry(
                SanctionAction.valueOf(row.getAction()),
                UUID.fromString(row.getTarget()),
                issuer(row.getActor(), row.getActorName()),
                Optional.ofNullable(row.getReason()),
                Instant.ofEpochMilli(row.getTs()),
                Optional.ofNullable(row.getExpiresAt()).map(Instant::ofEpochMilli),
                Optional.ofNullable(row.getIp()),
                ReasonLines.read(row.getReasonKey(), row.getReasonArgs()));
    }

    private static Issuer issuer(@Nullable String uuid, String name) {
        return Issuer.stored(Optional.ofNullable(uuid).map(UUID::fromString), name);
    }
}
