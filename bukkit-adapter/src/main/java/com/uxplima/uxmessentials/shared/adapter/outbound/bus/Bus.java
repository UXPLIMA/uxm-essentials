package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.ServerPing;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record Bus(BusPublisher publisher, RemoteSyncRegistry registry, long bootNonce) {

    public Bus {
        Objects.requireNonNull(publisher, "publisher");
        Objects.requireNonNull(registry, "registry");
    }

    public static Bus disabled(String serverId) {
        return new Bus(new NoOpBusPublisher(serverId), new RemoteSyncRegistry(), ServerPing.NO_NONCE);
    }

    private record NoOpBusPublisher(String serverId) implements BusPublisher {

        private NoOpBusPublisher {
            Objects.requireNonNull(serverId, "serverId");
        }

        @Override
        public void publish(NetworkMessage message) {}
    }
}
