package com.uxplima.uxmessentials.invrollback.adapter.outbound;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.invrollback.adapter.inbound.listener.SnapshotCaptureListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.InvrollbackPlaceholders;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ListenerInvrollbackPlaceholders implements InvrollbackPlaceholders {

    private final SnapshotCaptureListener captures;

    public ListenerInvrollbackPlaceholders(SnapshotCaptureListener captures) {
        this.captures = Objects.requireNonNull(captures, "captures");
    }

    @Override
    public Optional<Instant> lastCapture(PlayerRef who) {
        return captures.lastCapture(Objects.requireNonNull(who, "who").uuid()).map(SnapshotCaptureListener.Capture::at);
    }

    @Override
    public Optional<String> lastCause(PlayerRef who) {
        return captures.lastCapture(Objects.requireNonNull(who, "who").uuid())
                .map(capture -> capture.cause().name().toLowerCase(Locale.ROOT));
    }
}
