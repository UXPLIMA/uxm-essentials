package com.uxplima.uxmessentials.velocity;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.network.BusChannel;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.NetworkMessageCodec;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;

@NullMarked
final class BusBroker {

    private final Supplier<? extends Collection<RegisteredServer>> servers;
    private final ProxyFreezes freezes;
    private final Logger logger;
    private final MinecraftChannelIdentifier channel;

    BusBroker(Supplier<? extends Collection<RegisteredServer>> servers, ProxyFreezes freezes, Logger logger) {
        this.servers = Objects.requireNonNull(servers, "servers");
        this.freezes = Objects.requireNonNull(freezes, "freezes");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.channel = MinecraftChannelIdentifier.create(BusChannel.NAMESPACE, BusChannel.NAME);
    }

    void relay(PluginMessageEvent event) {
        Objects.requireNonNull(event, "event");
        event.setResult(PluginMessageEvent.ForwardResult.handled());
        if (!(event.getSource() instanceof ServerConnection sourceConnection)) {
            return;
        }
        String origin = decodeOrigin(event.getData());
        if (origin == null) {
            return;
        }
        if (proxyOnly(event.getData())) {
            return;
        }
        String sourceServer = sourceConnection.getServerInfo().getName();
        fanOut(event.getData(), origin, sourceServer);
        freezes.observe(event.getData(), sourceServer);
        if (NetworkMessageCodec.isServerPing(event.getData())) {
            sourceConnection.getServer().sendPluginMessage(channel, event.getData());
        }
    }

    static boolean proxyOnly(byte[] frame) {
        return NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.BEDROCK_PRESENCE)
                || NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.BEDROCK_FORM_REQUEST)
                || NetworkMessageCodec.isType(frame, NetworkMessage.MessageType.BEDROCK_FORM_ANSWER);
    }

    private void fanOut(byte[] frame, String origin, String sourceServerName) {
        int delivered = 0;
        for (RegisteredServer server : servers.get()) {
            String name = server.getServerInfo().getName();
            if (name.equals(origin) || name.equals(sourceServerName)) {
                continue;
            }
            if (server.sendPluginMessage(channel, frame)) {
                delivered++;
            }
        }
        logger.debug("relayed bus frame from {} to {} peer(s)", origin, delivered);
    }

    private @org.jspecify.annotations.Nullable String decodeOrigin(byte[] frame) {
        try {
            return NetworkMessageCodec.readOrigin(frame);
        } catch (IllegalArgumentException malformed) {
            logger.warn("dropping malformed bus frame ({} bytes): {}", frame.length, malformed.getMessage());
            return null;
        }
    }
}
