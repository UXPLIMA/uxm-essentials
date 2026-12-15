package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.messaging.application.port.StaffAudience;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RemoteSyncListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame.Action;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MessagingStaffAlerts {

    private final StaffAudience audience;
    private final MessageSink sink;
    private final Messages messages;
    private final Scheduler scheduler;
    private static final List<StaffMessageKey> ALERTS =
            List.of(StaffMessageKey.STAFF_ALERT_ENTER, StaffMessageKey.STAFF_ALERT_EXIT);

    private final String audienceNode;
    private final StaffActions network;

    public MessagingStaffAlerts(
            StaffAudience audience,
            MessageSink sink,
            Messages messages,
            Scheduler scheduler,
            String audienceNode,
            StaffActions network) {
        this.audience = Objects.requireNonNull(audience, "audience");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.audienceNode = Objects.requireNonNull(audienceNode, "audienceNode");
        this.network = Objects.requireNonNull(network, "network");
    }

    public RemoteSyncListener listener(BooleanSupplier live) {
        Objects.requireNonNull(live, "live");
        return StaffActions.listener(
                network.serverId(),
                Action.STAFF_NOTICE,
                frame -> ALERTS.stream()
                        .filter(alert -> alert.key().equals(frame.key()) && live.getAsBoolean())
                        .findFirst()
                        .ifPresent(alert -> fanOut(frame.target(), alert, frame.values())));
    }

    public void announceEnter(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        broadcast(who, StaffMessageKey.STAFF_ALERT_ENTER);
    }

    public void announceExit(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        broadcast(who, StaffMessageKey.STAFF_ALERT_EXIT);
    }

    private void broadcast(PlayerRef who, StaffMessageKey key) {
        Map<String, String> placeholders = Map.of("player", who.name());
        fanOut(who.uuid(), key, placeholders);
        network.notice(key.key(), placeholders);
    }

    private void fanOut(UUID who, StaffMessageKey key, Map<String, String> placeholders) {
        scheduler.onGlobal(() -> {
            for (PlayerRef recipient : audience.onlineWith(audienceNode)) {
                if (recipient.uuid().equals(who)) {
                    continue;
                }
                sink.deliver(recipient, messages.resolve(recipient, key, placeholders));
            }
        });
    }
}
