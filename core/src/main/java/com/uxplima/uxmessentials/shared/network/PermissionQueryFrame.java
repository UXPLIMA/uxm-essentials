package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PermissionQueryFrame(
        String originServer, UUID queryId, String toServer, UUID player, String node, String step)
        implements NetworkMessage {

    public static final String ASK = "ASK";

    public static final String HELD = "HELD";

    public static final String NOT_HELD = "NOT_HELD";

    public static final String NO_ANSWER = "NO_ANSWER";

    public PermissionQueryFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(queryId, "queryId");
        Objects.requireNonNull(toServer, "toServer");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(step, "step");
    }

    @Override
    public MessageType type() {
        return MessageType.PERMISSION_QUERY;
    }
}
