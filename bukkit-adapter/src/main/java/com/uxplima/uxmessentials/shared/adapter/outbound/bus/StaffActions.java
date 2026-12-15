package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame.Action;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffActions {

    private static final PlayerRef NOBODY = new PlayerRef(new UUID(0L, 0L), "-");

    private final BusPublisher bus;

    public StaffActions(BusPublisher bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    public String serverId() {
        return bus.serverId();
    }

    public void send(Action action, String server, PlayerRef target, String actorName, Map<String, String> values) {
        Objects.requireNonNull(server, "server");
        bus.publish(frame(action, server, target, actorName, "", values));
    }

    public void notice(String key, Map<String, String> values) {
        Objects.requireNonNull(key, "key");
        bus.publish(frame(Action.STAFF_NOTICE, "", NOBODY, "", key, values));
    }

    private StaffActionFrame frame(
            Action action, String server, PlayerRef target, String actorName, String key, Map<String, String> values) {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(target, "target");
        return new StaffActionFrame(
                bus.serverId(),
                UUID.randomUUID(),
                action.name(),
                server,
                target.uuid(),
                target.name(),
                actorName,
                key,
                values);
    }

    public static RemoteSyncListener listener(String server, Action action, Consumer<StaffActionFrame> handler) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(handler, "handler");
        RecentIds handled = new RecentIds();
        return message -> {
            if (message instanceof StaffActionFrame frame
                    && action.name().equals(frame.action())
                    && frame.isFor(server)
                    && handled.firstTime(frame.frameId())) {
                handler.accept(frame);
            }
        };
    }
}
