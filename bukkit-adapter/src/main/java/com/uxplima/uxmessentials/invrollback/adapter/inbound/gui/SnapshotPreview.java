package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
record SnapshotPreview(PlayerRef staff, PlayerRef target, Snapshot snapshot) {

    SnapshotPreview {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(snapshot, "snapshot");
    }

    SnapshotId snapshotId() {
        return snapshot.id();
    }
}
