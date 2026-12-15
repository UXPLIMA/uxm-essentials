package com.uxplima.uxmessentials.security.adapter;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RemoteSyncListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame.Action;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecurityStaffNotifier {

    public static final String NOTIFY_NODE = EnforcementPermissions.SECURITY_ALTS_NOTIFY;

    private static final List<SecurityMessageKey> NOTICES =
            List.of(SecurityMessageKey.SECURITY_ALTS_NOTIFY, SecurityMessageKey.SECURITY_CLIENT_FLAGGED);

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final Logger log;
    private final StaffActions network;

    public SecurityStaffNotifier(
            Server server, Scheduler scheduler, Messages messages, MessageSink sink, Logger log, StaffActions network) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.log = Objects.requireNonNull(log, "log");
        this.network = Objects.requireNonNull(network, "network");
    }

    public void notifyStaff(SecurityMessageKey key, Map<String, String> placeholders, String logLine) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        Objects.requireNonNull(logLine, "logLine");
        Map<String, String> safe = Map.copyOf(placeholders);
        log.info(logLine);
        scheduler.onGlobal(() -> fanOut(key, safe));
        network.notice(key.key(), safe);
    }

    public RemoteSyncListener listener() {
        return StaffActions.listener(
                network.serverId(),
                Action.STAFF_NOTICE,
                frame -> notice(frame.key()).ifPresent(key -> scheduler.onGlobal(() -> fanOut(key, frame.values()))));
    }

    private static Optional<SecurityMessageKey> notice(String key) {
        return NOTICES.stream().filter(notice -> notice.key().equals(key)).findFirst();
    }

    private void fanOut(SecurityMessageKey key, Map<String, String> placeholders) {
        for (Player player : server.getOnlinePlayers()) {
            if (player.hasPermission(NOTIFY_NODE)) {
                PlayerRef who = new PlayerRef(player.getUniqueId(), player.getName());
                sink.deliver(who, messages.resolve(who, key, placeholders));
            }
        }
    }
}
