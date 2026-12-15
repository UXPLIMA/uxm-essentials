package com.uxplima.uxmessentials.rest.route;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import com.google.gson.JsonElement;
import com.uxplima.uxmessentials.api.action.UxmFailure;
import com.uxplima.uxmessentials.api.action.UxmOutcome;
import com.uxplima.uxmessentials.api.action.UxmResult;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.Json;

public final class Writes {

    private Writes() {}

    public static HttpResponse outcome(CompletableFuture<UxmOutcome> pending) {
        UxmOutcome outcome = Reads.await(pending);
        return outcome.failure().map(Writes::refusal).orElseGet(Json::done);
    }

    public static <T> HttpResponse result(CompletableFuture<UxmResult<T>> pending, Function<T, JsonElement> render) {
        UxmResult<T> result = Reads.await(pending);
        Optional<UxmFailure> failure = result.failure();
        if (failure.isPresent()) {
            return refusal(failure.get());
        }
        return Json.ok(render.apply(result.valueOrThrow()));
    }

    private static HttpResponse refusal(UxmFailure failure) {
        return Json.refused(failure.code(), failure.message());
    }
}
