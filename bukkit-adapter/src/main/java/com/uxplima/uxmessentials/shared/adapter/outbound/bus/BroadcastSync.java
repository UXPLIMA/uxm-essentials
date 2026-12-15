package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.network.BroadcastFrame;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BroadcastSync {

    private BroadcastSync() {}

    public static Consumer<String> publisher(BusPublisher bus) {
        Objects.requireNonNull(bus, "bus");
        return body -> bus.publish(new BroadcastFrame(bus.serverId(), UUID.randomUUID(), body));
    }

    public static void register(RemoteSyncRegistry registry, Consumer<String> showHere) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(showHere, "showHere");
        RecentIds seen = new RecentIds();
        registry.register(message -> {
            if (message instanceof BroadcastFrame broadcast && seen.firstTime(broadcast.broadcastId())) {
                showHere.accept(broadcast.body());
            }
        });
    }
}
