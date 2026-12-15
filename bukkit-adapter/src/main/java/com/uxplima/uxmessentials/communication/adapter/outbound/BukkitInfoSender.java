package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.communication.domain.InfoPage;
import com.uxplima.uxmessentials.communication.domain.PlaceholderBindings;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitInfoSender {

    private final MessageSink sink;

    public BukkitInfoSender(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public void send(PlayerRef viewer, InfoPage page) {
        Objects.requireNonNull(page, "page");
        send(viewer, page.lines());
    }

    public void send(PlayerRef viewer, List<String> lines) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(lines, "lines");
        PlaceholderBindings bindings = PlaceholderBindings.empty().with("player", StyledText.escape(viewer.name()));
        for (String line : lines) {
            sink.deliver(viewer, bindings.apply(HudText.lineFor(viewer.uuid(), line)));
        }
    }
}
