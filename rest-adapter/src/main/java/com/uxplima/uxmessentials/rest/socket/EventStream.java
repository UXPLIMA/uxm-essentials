package com.uxplima.uxmessentials.rest.socket;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.rest.http.HttpRequest;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestServer;

public final class EventStream implements RestServer.Upgrade, AutoCloseable {

    private final String path;
    private final int maxSubscribers;
    private final Set<EventSocket> live = ConcurrentHashMap.newKeySet();
    private final Logger log;

    public EventStream(String path, int maxSubscribers, Logger log) {
        this.path = Objects.requireNonNull(path, "path");
        if (maxSubscribers < 1) {
            throw new IllegalArgumentException("maxSubscribers must be at least one: " + maxSubscribers);
        }
        this.maxSubscribers = maxSubscribers;
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean handles(HttpRequest request) {
        return path.equals(request.path());
    }

    @Override
    public Optional<HttpResponse> take(HttpRequest request, String caller, Socket socket) throws IOException {
        Optional<HttpResponse> refusal = Handshake.refusalFor(request);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (live.size() >= maxSubscribers) {
            log.warning("Refused an event stream for " + caller + ": already " + maxSubscribers
                    + " connections, which is max-subscribers in rest.conf.");
            return Optional.of(Json.error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "too-many-subscribers",
                    "this listener already has " + maxSubscribers + " event streams open"));
        }
        InputStream in = socket.getInputStream();
        OutputStream out = socket.getOutputStream();
        out.write(Handshake.acceptFor(request).orElseThrow());
        out.flush();

        EventSocket subscriber = new EventSocket(socket, in, out, caller);
        live.add(subscriber);
        log.log(Level.FINE, "event stream opened for {0}", caller);
        try {
            subscriber.listen();
        } finally {
            live.remove(subscriber);
            log.log(Level.FINE, "event stream closed for {0}", caller);
        }
        return Optional.empty();
    }

    public void publish(String name, JsonObject data) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(data, "data");
        if (live.isEmpty()) {
            return;
        }
        String message = null;
        for (EventSocket subscriber : live) {
            if (!subscriber.wants(name)) {
                continue;
            }
            if (message == null) {
                message = Json.write(envelope(name, data));
            }
            subscriber.deliver(message);
        }
    }

    public boolean wanted(String name) {
        for (EventSocket subscriber : live) {
            if (subscriber.wants(name)) {
                return true;
            }
        }
        return false;
    }

    public int subscribers() {
        return live.size();
    }

    private static JsonObject envelope(String name, JsonObject data) {
        JsonObject json = new JsonObject();
        json.addProperty("event", name);
        json.add("data", data);
        return json;
    }

    @Override
    public void close() {
        live.forEach(subscriber -> subscriber.closeWith(Frame.CLOSE_GOING_AWAY, "the server is shutting down"));
        live.clear();
    }
}
