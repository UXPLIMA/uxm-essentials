package com.uxplima.uxmessentials.rest.http;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RestServer implements AutoCloseable {

    static final int READ_TIMEOUT_MILLIS = 10_000;

    private static final long SHUTDOWN_SECONDS = 5;

    private final ServerSocket socket;
    private final ExecutorService connections;
    private final Router router;
    private final RequestFilter filter;
    private final Upgrade upgrade;
    private final Logger log;

    private RestServer(ServerSocket socket, Router router, RequestFilter filter, Upgrade upgrade, Logger log) {
        this.socket = socket;
        this.router = router;
        this.filter = filter;
        this.upgrade = upgrade;
        this.log = log;
        this.connections = Executors.newVirtualThreadPerTaskExecutor();
    }

    public static RestServer start(String bind, int port, Router router, RequestFilter filter, Logger log)
            throws IOException {
        return start(bind, port, router, filter, Upgrade.none(), log);
    }

    public static RestServer start(
            String bind, int port, Router router, RequestFilter filter, Upgrade upgrade, Logger log)
            throws IOException {
        Objects.requireNonNull(bind, "bind");
        Objects.requireNonNull(router, "router");
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(upgrade, "upgrade");
        Objects.requireNonNull(log, "log");
        ServerSocket socket = new ServerSocket();
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(InetAddress.getByName(bind), port));
        RestServer server = new RestServer(socket, router, filter, upgrade, log);
        server.connections.execute(server::acceptLoop);
        return server;
    }

    public int port() {
        return socket.getLocalPort();
    }

    private void acceptLoop() {
        while (!socket.isClosed()) {
            try {
                Socket client = socket.accept();
                connections.execute(() -> serve(client));
            } catch (IOException failure) {
                if (!socket.isClosed()) {
                    log.log(Level.WARNING, "could not accept a connection", failure);
                }
            }
        }
    }

    private void serve(Socket client) {
        try (Socket open = client) {
            open.setSoTimeout(READ_TIMEOUT_MILLIS);
            InputStream in = open.getInputStream();
            OutputStream out = open.getOutputStream();

            HttpRequest request;
            try {
                request = RequestReader.read(in);
            } catch (HttpException refused) {
                answer(out, Json.error(refused.status(), "bad-request", String.valueOf(refused.getMessage())));
                return;
            }
            if (upgrade.handles(request)) {
                upgrade(request, open, out);
                return;
            }
            answer(out, dispatch(router, filter, request, log));
        } catch (IOException gone) {
            log.log(Level.FINE, "connection ended before it was answered", gone);
        }
    }

    private void upgrade(HttpRequest request, Socket open, OutputStream out) throws IOException {
        Optional<Router.Match> match = router.find(request);
        if (match.isEmpty()) {
            answer(out, Json.error(HttpStatus.NOT_FOUND, "no-route", "nothing answers " + request.path()));
            return;
        }
        RequestFilter.Decision decision = filter.before(request, match.get().route());
        if (decision.refusal().isPresent()) {
            answer(out, decision.refusal().get());
            return;
        }
        upgrade.take(request, decision.caller(), open).ifPresent(refusal -> {
            try {
                answer(out, refusal);
            } catch (IOException gone) {
                log.log(Level.FINE, "the connection ended before the upgrade could be refused", gone);
            }
        });
    }

    private static void answer(OutputStream out, HttpResponse response) throws IOException {
        out.write(response.toBytes());
        out.flush();
    }

    public static HttpResponse dispatch(Router router, RequestFilter filter, HttpRequest request, Logger log) {
        try {
            Optional<Router.Match> match = router.find(request);
            if (match.isEmpty()) {
                return Json.error(HttpStatus.NOT_FOUND, "no-route", "nothing answers " + request.path());
            }
            RequestFilter.Decision decision = filter.before(request, match.get().route());
            if (decision.refusal().isPresent()) {
                return decision.refusal().get();
            }
            RestRequest attributed = match.get().request().withCaller(decision.caller());
            return match.get().route().handler().handle(attributed);
        } catch (HttpException refused) {
            return Json.error(refused.status(), codeFor(refused.status()), String.valueOf(refused.getMessage()));
        } catch (RuntimeException failure) {
            log.log(Level.SEVERE, "a request handler threw", failure);
            return Json.error(HttpStatus.INTERNAL_ERROR, "internal-error", "the request could not be completed");
        }
    }

    private static String codeFor(int status) {
        return switch (status) {
            case HttpStatus.NOT_FOUND -> "not-found";
            case HttpStatus.METHOD_NOT_ALLOWED -> "wrong-method";
            case HttpStatus.NOT_IMPLEMENTED -> "not-implemented";
            case HttpStatus.PAYLOAD_TOO_LARGE -> "too-large";
            case HttpStatus.SERVICE_UNAVAILABLE -> "module-off";
            case HttpStatus.GATEWAY_TIMEOUT -> "timed-out";
            default -> "bad-request";
        };
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException failure) {
            log.log(Level.FINE, "the listener socket was already closed", failure);
        }
        connections.shutdown();
        try {
            if (!connections.awaitTermination(SHUTDOWN_SECONDS, TimeUnit.SECONDS)) {
                connections.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            connections.shutdownNow();
        }
    }

    public interface Upgrade {

        boolean handles(HttpRequest request);

        Optional<HttpResponse> take(HttpRequest request, String caller, Socket socket) throws IOException;

        static Upgrade none() {
            return new Upgrade() {
                @Override
                public boolean handles(HttpRequest request) {
                    return false;
                }

                @Override
                public Optional<HttpResponse> take(HttpRequest request, String caller, Socket socket) {
                    throw new IllegalStateException("this listener upgrades nothing");
                }
            };
        }
    }

    @FunctionalInterface
    public interface RequestFilter {

        Decision before(HttpRequest request, Route route);

        static RequestFilter allowing() {
            return (request, route) -> Decision.accept("test");
        }

        record Decision(Optional<HttpResponse> refusal, String caller) {

            public Decision {
                Objects.requireNonNull(refusal, "refusal");
                Objects.requireNonNull(caller, "caller");
            }

            public static Decision accept(String caller) {
                return new Decision(Optional.empty(), caller);
            }

            public static Decision refuse(HttpResponse response) {
                return new Decision(Optional.of(response), "refused");
            }
        }
    }
}
