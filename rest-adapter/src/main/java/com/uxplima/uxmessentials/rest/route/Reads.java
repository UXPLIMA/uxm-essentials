package com.uxplima.uxmessentials.rest.route;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

import com.google.gson.JsonElement;
import com.uxplima.uxmessentials.rest.http.HttpException;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.view.Views;

public final class Reads {

    static final long TIMEOUT_SECONDS = 10;

    private Reads() {}

    public static <T> T module(Optional<T> query, String moduleId) {
        return query.orElseThrow(() -> new HttpException(
                HttpStatus.SERVICE_UNAVAILABLE, "the " + moduleId + " module is switched off on this server"));
    }

    public static <T> T await(CompletableFuture<T> future) {
        return await(future, TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    static <T> T await(CompletableFuture<T> future, long timeout, TimeUnit unit) {
        try {
            return future.get(timeout, unit);
        } catch (TimeoutException tooSlow) {
            throw new HttpException(HttpStatus.GATEWAY_TIMEOUT, "the server did not answer in time");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new HttpException(HttpStatus.SERVICE_UNAVAILABLE, "the listener is shutting down");
        } catch (ExecutionException | CompletionException failed) {
            Throwable cause = failed.getCause() == null ? failed : failed.getCause();
            throw new IllegalStateException("the query failed: " + cause.getMessage(), cause);
        }
    }

    public static <T> HttpResponse found(Optional<T> value, String what, Function<T, JsonElement> render) {
        return Json.ok(render.apply(value.orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, "no " + what))));
    }

    public static int limit(RestRequest request, int fallback, int max) {
        int asked = request.intQuery("limit", fallback);
        if (asked < 1) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "limit must be at least one: " + asked);
        }
        return Math.min(asked, max);
    }

    public static Optional<UUID> uuidQuery(RestRequest request, String name) {
        return request.http().queryParam(name).map(raw -> {
            try {
                return UUID.fromString(raw);
            } catch (IllegalArgumentException notAUuid) {
                throw new HttpException(HttpStatus.BAD_REQUEST, name + " is not a uuid: " + raw);
            }
        });
    }

    public static <T> HttpResponse list(Collection<T> items, Function<T, JsonElement> render) {
        return Json.ok(Views.each(items, render));
    }
}
