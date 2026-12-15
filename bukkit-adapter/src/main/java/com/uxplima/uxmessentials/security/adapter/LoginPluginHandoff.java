package com.uxplima.uxmessentials.security.adapter;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class LoginPluginHandoff {

    private static final List<String> LOGIN_EVENTS =
            List.of("fr.xephi.authme.events.LoginEvent", "com.nickuc.login.api.events.bukkit.LoginEvent");

    private final Plugin plugin;
    private final Logger log;
    private @Nullable Listener registered;

    public LoginPluginHandoff(Plugin plugin, Logger log) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.log = Objects.requireNonNull(log, "log");
    }

    public boolean hook(Consumer<Player> onAuthenticated) {
        Objects.requireNonNull(onAuthenticated, "onAuthenticated");
        Optional<Class<? extends Event>> found = firstAvailable();
        if (found.isEmpty()) {
            return false;
        }
        Class<? extends Event> eventType = found.get();
        Listener listener = new Listener() {};
        plugin.getServer()
                .getPluginManager()
                .registerEvent(
                        eventType,
                        listener,
                        EventPriority.MONITOR,
                        (ignored, event) -> {
                            if (eventType.isInstance(event)) {
                                playerOf(event).ifPresent(onAuthenticated);
                            }
                        },
                        plugin);
        registered = listener;
        log.info("event=security_login_plugin_hooked event_class={}", eventType.getName());
        return true;
    }

    public void unhook() {
        if (registered != null) {
            HandlerList.unregisterAll(registered);
            registered = null;
        }
    }

    private static Optional<Class<? extends Event>> firstAvailable() {
        for (String name : LOGIN_EVENTS) {
            try {
                Class<?> found = Class.forName(name);
                if (Event.class.isAssignableFrom(found)) {
                    return Optional.of(found.asSubclass(Event.class));
                }
            } catch (ClassNotFoundException notInstalled) {
                // ignored
            }
        }
        return Optional.empty();
    }

    private Optional<Player> playerOf(Event event) {
        try {
            Object player = event.getClass().getMethod("getPlayer").invoke(event);
            return player instanceof Player live ? Optional.of(live) : Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException unusable) {
            log.warn(
                    "event=security_login_plugin_event_unreadable event_class={}",
                    event.getClass().getName());
            return Optional.empty();
        }
    }
}
