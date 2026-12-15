package com.uxplima.uxmessentials.persistence.invrollback;

import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotCause;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;
import com.uxplima.uxmessentials.persistence.jooq.tables.InvSnapshots;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.InvSnapshotsRecord;
import org.jooq.Record;
import org.jspecify.annotations.Nullable;

final class SnapshotRows {

    private SnapshotRows() {}

    static Snapshot toSnapshot(Record row) {
        InvSnapshots t = InvSnapshots.INV_SNAPSHOTS;
        SnapshotId id = SnapshotId.parse(row.get(t.ID));
        UUID owner = UUID.fromString(row.get(t.OWNER));
        SnapshotCause cause = SnapshotCause.valueOf(row.get(t.CAUSE));
        Instant createdAt = Instant.ofEpochMilli(row.get(t.CREATED_AT));
        return Snapshot.of(id, owner, cause, createdAt, decode(row.get(t.CONTENTS)));
    }

    static void apply(InvSnapshotsRecord record, Snapshot snapshot) {
        record.setId(snapshot.id().asText())
                .setOwner(snapshot.owner().toString())
                .setCause(snapshot.cause().name())
                .setCreatedAt(snapshot.createdAt().toEpochMilli())
                .setContents(encode(snapshot.contents()));
    }

    static @Nullable String encode(byte[] contents) {
        return contents.length == 0 ? null : Base64.getEncoder().encodeToString(contents);
    }

    static byte[] decode(@Nullable String cell) {
        if (cell == null || cell.isBlank()) {
            return new byte[0];
        }
        return Base64.getDecoder().decode(cell);
    }
}
