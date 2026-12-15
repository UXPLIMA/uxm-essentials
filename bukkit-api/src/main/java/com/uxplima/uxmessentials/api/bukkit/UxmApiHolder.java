package com.uxplima.uxmessentials.api.bukkit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class UxmApiHolder {

    private static final Object LOCK = new Object();

    private static final List<Consumer<UxmEssentialsApi>> WAITING = new ArrayList<>();

    private static @Nullable UxmEssentialsApi current;

    private UxmApiHolder() {}

    public static void install(UxmEssentialsApi api) {
        Objects.requireNonNull(api, "api");
        List<Consumer<UxmEssentialsApi>> waiting;
        synchronized (LOCK) {
            current = api;
            waiting = List.copyOf(WAITING);
        }
        for (Consumer<UxmEssentialsApi> consumer : waiting) {
            consumer.accept(api);
        }
    }

    public static void uninstall() {
        synchronized (LOCK) {
            current = null;
        }
    }

    static void forgetWaiting() {
        synchronized (LOCK) {
            WAITING.clear();
        }
    }

    static @Nullable UxmEssentialsApi current() {
        synchronized (LOCK) {
            return current;
        }
    }

    static void whenReady(Consumer<UxmEssentialsApi> consumer) {
        Objects.requireNonNull(consumer, "consumer");
        UxmEssentialsApi api;
        synchronized (LOCK) {
            WAITING.add(consumer);
            api = current;
        }
        if (api != null) {
            consumer.accept(api);
        }
    }
}
