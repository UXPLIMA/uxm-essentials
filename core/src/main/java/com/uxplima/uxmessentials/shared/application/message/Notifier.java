package com.uxplima.uxmessentials.shared.application.message;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public final class Notifier {

    private final Messages messages;
    private final MessageSink sink;

    public Notifier(Messages messages, MessageSink sink) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public void send(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        sink.deliver(viewer, messages.resolve(viewer, key, placeholders));
    }

    public void send(PlayerRef viewer, MessageLine line) {
        send(viewer, line.key(), line.args());
    }

    public void send(PlayerRef viewer, MessageLine line, Runnable unreached) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(unreached, "unreached");
        sink.deliver(viewer, messages.resolve(viewer, line.key(), line.args()), unreached);
    }

    public void send(PlayerRef viewer, MessageKey key) {
        send(viewer, key, Map.of());
    }

    public String render(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        return messages.resolve(viewer, key, placeholders);
    }

    public String fragment(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        return messages.fragment(viewer, key, placeholders);
    }
}
