package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec.Summary;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.shared.domain.DurationText;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class SnapshotDisplay {

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private SnapshotDisplay() {}

    static Map<String, String> base(PlayerRef target, Snapshot snapshot, Summary summary, Instant now) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", target.name());
        placeholders.put("cause", snapshot.cause().name());
        placeholders.put("time", time(snapshot.createdAt()));
        placeholders.put("ago", DurationText.humanize(Duration.between(snapshot.createdAt(), now)));
        placeholders.put("items", Integer.toString(summary.carriedItems()));
        placeholders.put("armor", Integer.toString(summary.armor()));
        placeholders.put("ender", Integer.toString(summary.ender()));
        return placeholders;
    }

    static Map<String, String> location(Position position) {
        return Map.of(
                "world", position.world().name(),
                "x", Integer.toString(position.blockX()),
                "y", Integer.toString(position.blockY()),
                "z", Integer.toString(position.blockZ()));
    }

    static String label(Position position) {
        return position.world().name() + " " + position.blockX() + ", " + position.blockY() + ", " + position.blockZ();
    }

    static String time(Instant instant) {
        return TIMESTAMP.format(instant);
    }
}
