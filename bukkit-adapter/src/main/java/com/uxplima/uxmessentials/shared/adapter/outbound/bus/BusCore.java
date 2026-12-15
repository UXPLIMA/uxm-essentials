package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.NetworkMessageCodec;
import com.uxplima.uxmessentials.shared.network.ServerPing;
import com.uxplima.uxmessentials.shared.network.UnknownMessageTypeException;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class BusCore implements BusPublisher {

    private final BusTransport transport;
    private final String serverId;
    private final RemoteSyncRegistry registry;
    private final DuplicateServerNames duplicates;
    private final Logger log;

    BusCore(
            BusTransport transport,
            String serverId,
            RemoteSyncRegistry registry,
            DuplicateServerNames duplicates,
            Logger log) {
        this.transport = Objects.requireNonNull(transport, "transport");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.duplicates = Objects.requireNonNull(duplicates, "duplicates");
        this.log = Objects.requireNonNull(log, "log");
    }

    void start() {
        transport.start(this::onFrame);
    }

    void stop() {
        transport.stop();
    }

    @Override
    public String serverId() {
        return serverId;
    }

    @Override
    public void publish(NetworkMessage message) {
        Objects.requireNonNull(message, "message");
        transport.send(NetworkMessageCodec.encode(message));
    }

    void onFrame(byte[] frame) {
        NetworkMessage message;
        try {
            message = NetworkMessageCodec.decode(frame);
        } catch (UnknownMessageTypeException newer) {
            log.debug("dropping bus frame of unknown type {}", String.valueOf(newer.wireTag()));
            return;
        } catch (IllegalArgumentException malformed) {
            log.warn("dropping malformed inbound bus frame: {}", String.valueOf(malformed.getMessage()));
            return;
        }
        if (serverId.equals(message.originServer())) {
            if (message instanceof ServerPing ping) {
                duplicates.inspect(ping);
            }
            return;
        }
        registry.dispatch(message, this::logListenerFailure);
    }

    private void logListenerFailure(NetworkMessage message, RuntimeException failure) {
        log.error("remote sync listener failed for " + message.type(), failure);
    }
}
