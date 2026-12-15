package com.uxplima.uxmessentials.shared.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record StaffActionFrame(
        String originServer,
        UUID frameId,
        String action,
        String toServer,
        UUID target,
        String targetName,
        String actorName,
        String key,
        Map<String, String> values)
        implements NetworkMessage {

    public static final int MAX_VALUES = 32;

    public enum Action {
        KICK,
        SECURITY_FORCE,
        SECURITY_REVOKED,
        STAFF_MODE,
        CLIENT_BRAND_ASK,
        CLIENT_BRAND_ANSWER,
        STAFF_NOTICE;

        public static Optional<Action> named(String name) {
            for (Action action : values()) {
                if (action.name().equals(name)) {
                    return Optional.of(action);
                }
            }
            return Optional.empty();
        }
    }

    public StaffActionFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(toServer, "toServer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(actorName, "actorName");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(values, "values");
        if (values.size() > MAX_VALUES) {
            throw new IllegalArgumentException("a staff action carries at most " + MAX_VALUES + " values");
        }
        values = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public boolean isFor(String server) {
        return toServer.isEmpty() ? Action.STAFF_NOTICE.name().equals(action) : toServer.equals(server);
    }

    @Override
    public MessageType type() {
        return MessageType.STAFF_ACTION;
    }
}
