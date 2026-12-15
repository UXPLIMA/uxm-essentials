package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec.Summary;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import org.jspecify.annotations.NullMarked;

@NullMarked
record SnapshotCard(Snapshot snapshot, Summary summary) {

    SnapshotCard {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(summary, "summary");
    }
}
