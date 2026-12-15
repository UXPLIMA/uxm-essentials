package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandDescriptions {

    public static final String PREFIX = "describe.";

    private CommandDescriptions() {}

    public static String of(Messages messages, PlayerRef viewer, String commandId, String english) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(commandId, "commandId");
        Objects.requireNonNull(english, "english");
        String key = PREFIX + commandId;
        String line = messages.resolve(viewer, new DescriptionKey(key), Map.of());
        return line.isBlank() || line.equals(key) ? english : line;
    }

    private record DescriptionKey(String key) implements MessageKey {}
}
