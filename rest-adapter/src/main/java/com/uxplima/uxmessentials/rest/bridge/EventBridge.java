package com.uxplima.uxmessentials.rest.bridge;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.rest.socket.EventStream;

public final class EventBridge implements Listener, AutoCloseable {

    static final int QUEUE_LIMIT = 10_000;

    private final EventStream stream;
    private final Logger log;
    private final Map<Class<? extends UxmEvent>, String> names = new HashMap<>();
    private final BlockingQueue<Pending> waiting = new ArrayBlockingQueue<>(QUEUE_LIMIT);
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean warned = new AtomicBoolean();
    private final Thread sender;

    public EventBridge(EventStream stream, Logger log) {
        this.stream = Objects.requireNonNull(stream, "stream");
        this.log = Objects.requireNonNull(log, "log");
        PublishedEvents.ALL.forEach(type -> names.put(type, EventNames.of(type)));
        this.sender = Thread.ofVirtual().name("uxmessentials-rest-events").unstarted(this::send);
    }

    public void register(Plugin plugin, PluginManager plugins) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(plugins, "plugins");
        sender.start();
        names.forEach((type, name) -> plugins.registerEvent(
                type,
                this,
                EventPriority.MONITOR,
                (listener, event) -> {
                    if (type.isInstance(event)) {
                        offer(name, type.cast(event));
                    }
                },
                plugin,
                true));
        log.log(Level.FINE, "the event stream is watching {0} kinds of event", names.size());
    }

    private void offer(String name, UxmEvent event) {
        if (!stream.wanted(name)) {
            return;
        }
        JsonObject data = EventJson.of(event);
        if (!waiting.offer(new Pending(name, data))) {
            waiting.poll();
            waiting.offer(new Pending(name, data));
            if (warned.compareAndSet(false, true)) {
                log.warning("The event stream is further behind than " + QUEUE_LIMIT
                        + " events and is dropping the oldest. A subscriber is not reading fast enough.");
            }
        }
    }

    private void send() {
        while (running.get()) {
            try {
                Pending next = waiting.take();
                stream.publish(next.name(), next.data());
            } catch (InterruptedException stopping) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException failure) {
                log.log(Level.WARNING, "an event could not be sent to the stream", failure);
            }
        }
    }

    @Override
    public void close() {
        running.set(false);
        sender.interrupt();
    }

    private record Pending(String name, JsonObject data) {}
}
