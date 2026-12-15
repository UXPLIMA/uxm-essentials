package com.uxplima.uxmessentials.shared.application.message;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CatalogLines {

    private static final CatalogLines NONE = new CatalogLines((viewer, key, arguments) -> key.key(), key -> false);

    private final Messages messages;
    private final Predicate<String> declared;

    public CatalogLines(Messages messages, Predicate<String> declared) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.declared = Objects.requireNonNull(declared, "declared");
    }

    public static CatalogLines none() {
        return NONE;
    }

    public boolean isCatalogLine(String line) {
        return reference(line).isPresent();
    }

    public String expand(PlayerRef viewer, String line) {
        Objects.requireNonNull(viewer, "viewer");
        Optional<CatalogLine> reference = reference(line);
        if (reference.isEmpty()) {
            return line;
        }
        String key = reference.get().key();
        return messages.resolveAsWritten(viewer, () -> key, reference.get().arguments());
    }

    private Optional<CatalogLine> reference(String line) {
        Objects.requireNonNull(line, "line");
        return CatalogLine.parse(line).filter(reference -> declared.test(reference.key()));
    }
}
