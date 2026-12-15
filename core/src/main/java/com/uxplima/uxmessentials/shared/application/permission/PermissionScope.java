package com.uxplima.uxmessentials.shared.application.permission;

import java.util.Objects;
import java.util.Optional;

public final class PermissionScope {

    private static final ThreadLocal<PermissionSnapshot> CURRENT = new ThreadLocal<>();

    private PermissionScope() {}

    public static void runWith(PermissionSnapshot snapshot, Runnable body) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(body, "body");
        PermissionSnapshot previous = CURRENT.get();
        CURRENT.set(snapshot);
        try {
            body.run();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static Optional<PermissionSnapshot> current() {
        return Optional.ofNullable(CURRENT.get());
    }
}
