package com.uxplima.uxmessentials.velocity;

import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.network.BedrockFormAnswerFrame;
import com.uxplima.uxmessentials.shared.network.BedrockFormRequestFrame;
import com.uxplima.uxmessentials.shared.network.BedrockPresenceFrame;
import com.uxplima.uxmessentials.shared.network.BusChannel;
import com.uxplima.uxmessentials.shared.network.FrameSeal;
import com.uxplima.uxmessentials.shared.network.NetworkMessageCodec;
import com.uxplima.uxmessentials.shared.network.ProxyConnectionFrame;
import com.uxplima.uxmlib.bedrock.BedrockFormCodec;
import com.uxplima.uxmlib.bedrock.BedrockFormRequest;
import com.uxplima.uxmlib.bedrock.BedrockFormResponse;
import com.uxplima.uxmlib.bedrock.CumulusForms;
import org.geysermc.cumulus.form.Form;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;

@NullMarked
final class ProxyBedrockForms {

    static final int MAX_WAITING = 8;

    private final FrameSeal seal;
    private final GeyserPlayers geyser;
    private final Connections connections;
    private final Supplier<UUID> ids;
    private final Logger logger;

    private final Map<UUID, LinkedHashMap<Long, String>> waiting = new HashMap<>();

    interface GeyserPlayers {

        Optional<BedrockPresenceFrame> presence(UUID player, String server, UUID frameId);

        boolean send(UUID player, Form form);
    }

    interface Connections {

        void send(UUID player, String server, byte[] sealed);
    }

    ProxyBedrockForms(
            FrameSeal seal, GeyserPlayers geyser, Connections connections, Supplier<UUID> ids, Logger logger) {
        this.seal = Objects.requireNonNull(seal, "seal");
        this.geyser = Objects.requireNonNull(geyser, "geyser");
        this.connections = Objects.requireNonNull(connections, "connections");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    void connected(UUID player, String server) {
        geyser.presence(player, server, ids.get())
                .ifPresent(
                        presence -> connections.send(player, server, seal.seal(NetworkMessageCodec.encode(presence))));
    }

    synchronized void left(UUID player) {
        waiting.remove(Objects.requireNonNull(player, "player"));
    }

    void request(UUID carrier, String server, byte[] sealed) {
        Objects.requireNonNull(carrier, "carrier");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(sealed, "sealed");
        FrameSeal.Check verdict = seal.check(sealed);
        if (verdict != FrameSeal.Check.TRUSTED) {
            logger.warn("refused a Bedrock form request from {}: {}", server, verdict);
            return;
        }
        BedrockFormRequestFrame frame;
        try {
            if (!(NetworkMessageCodec.decode(FrameSeal.frame(sealed)) instanceof BedrockFormRequestFrame request)) {
                return;
            }
            frame = request;
        } catch (IllegalArgumentException unreadable) {
            logger.warn("dropped an unreadable Bedrock form request from {}", server);
            return;
        }
        if (!frame.player().equals(carrier)) {
            logger.warn("refused a Bedrock form request from {} carried by another player", server);
            return;
        }
        hold(carrier, frame.requestId(), server);
        BedrockFormRequest form;
        try {
            form = BedrockFormCodec.decodeRequest(Base64.getDecoder().decode(frame.form()));
        } catch (IllegalArgumentException unreadable) {
            logger.warn("dropped an unreadable Bedrock form from {}: {}", server, unreadable.getMessage());
            answered(carrier, frame.requestId(), BedrockFormResponse.CLOSED);
            return;
        }
        boolean shown;
        try {
            shown = geyser.send(
                    carrier, CumulusForms.toForm(form, answer -> answered(carrier, frame.requestId(), answer)));
        } catch (RuntimeException failed) {
            logger.warn("Geyser could not show a form from {}: {}", server, failed.toString());
            shown = false;
        }
        if (!shown) {
            answered(carrier, frame.requestId(), BedrockFormResponse.CLOSED);
        }
    }

    private void answered(UUID player, long requestId, BedrockFormResponse answer) {
        String server = take(player, requestId);
        if (server == null) {
            return;
        }
        BedrockFormAnswerFrame frame = new BedrockFormAnswerFrame(
                ProxyConnectionFrame.PROXY,
                ids.get(),
                server,
                player,
                requestId,
                Base64.getEncoder().encodeToString(BedrockFormCodec.encode(answer)));
        byte[] body = NetworkMessageCodec.encode(frame);
        if (body.length + FrameSeal.TRAILER_BYTES > BusChannel.MAX_FRAME_BYTES) {
            body = NetworkMessageCodec.encode(new BedrockFormAnswerFrame(
                    ProxyConnectionFrame.PROXY,
                    frame.frameId(),
                    server,
                    player,
                    requestId,
                    Base64.getEncoder().encodeToString(BedrockFormCodec.encode(BedrockFormResponse.CLOSED))));
        }
        connections.send(player, server, seal.seal(body));
    }

    private synchronized void hold(UUID player, long requestId, String server) {
        LinkedHashMap<Long, String> theirs = waiting.computeIfAbsent(player, unused -> new LinkedHashMap<>());
        theirs.put(requestId, server);
        if (theirs.size() > MAX_WAITING) {
            Iterator<Long> oldest = theirs.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
    }

    private synchronized @org.jspecify.annotations.Nullable String take(UUID player, long requestId) {
        LinkedHashMap<Long, String> theirs = waiting.get(player);
        if (theirs == null) {
            return null;
        }
        String server = theirs.remove(requestId);
        if (theirs.isEmpty()) {
            waiting.remove(player);
        }
        return server;
    }
}
