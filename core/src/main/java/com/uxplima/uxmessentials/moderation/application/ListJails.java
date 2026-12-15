package com.uxplima.uxmessentials.moderation.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.JailDirectory;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListJails {

    private final JailDirectory directory;
    private final Notifier notifier;

    public ListJails(JailDirectory directory, Notifier notifier) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void list(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        List<String> names = directory.names();
        if (names.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.JAILS_EMPTY);
            return;
        }
        notifier.send(actor, ModerationMessageKey.JAILS_HEADER, Map.of("count", Integer.toString(names.size())));
        names.forEach(name -> notifier.send(actor, ModerationMessageKey.JAILS_ENTRY, Map.of("jail", name)));
    }

    public List<String> suggestionNames() {
        return directory.peekNames();
    }

    public List<String> names() {
        return directory.names();
    }
}
