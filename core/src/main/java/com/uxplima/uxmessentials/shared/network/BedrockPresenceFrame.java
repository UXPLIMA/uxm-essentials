package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record BedrockPresenceFrame(
        String originServer,
        UUID frameId,
        UUID player,
        String server,
        String xuid,
        String platform,
        String inputMode,
        String uiProfile,
        String version,
        String language)
        implements NetworkMessage {

    public BedrockPresenceFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(xuid, "xuid");
        Objects.requireNonNull(platform, "platform");
        Objects.requireNonNull(inputMode, "inputMode");
        Objects.requireNonNull(uiProfile, "uiProfile");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(language, "language");
    }

    @Override
    public MessageType type() {
        return MessageType.BEDROCK_PRESENCE;
    }
}
