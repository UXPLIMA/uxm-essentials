package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.action.UxmOutcome;
import com.uxplima.uxmessentials.api.action.UxmPlayerWarpsActions;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmPlayerWarpsQuery;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpException;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class PlayerWarpsRoutes {

    private static final int PAGE_CAP = 100;

    private PlayerWarpsRoutes() {}

    public static List<Route> of(UxmEssentialsApi api, ActionsFor actions) {
        return List.of(
                Route.of("GET", PREFIX + "/playerwarps", Scopes.READ, request -> page(api, request)),
                Route.of("GET", PREFIX + "/playerwarps/{name}", Scopes.READ, request -> warp(api, request)),
                Route.of("GET", PREFIX + "/players/{uuid}/playerwarps", Scopes.READ, request -> owned(api, request)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/playerwarps",
                        Scopes.WRITE,
                        request -> create(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/playerwarps/{name}/relocate",
                        Scopes.WRITE,
                        request -> relocate(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/playerwarps/{name}/rename",
                        Scopes.WRITE,
                        request -> rename(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/playerwarps/{name}/archive",
                        Scopes.WRITE,
                        request -> archive(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/playerwarps/{name}/restore",
                        Scopes.WRITE,
                        request -> restore(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/playerwarps/{name}/delete",
                        Scopes.WRITE,
                        request -> delete(actions, request)));
    }

    private static HttpResponse page(UxmEssentialsApi api, RestRequest request) {
        int page = request.intQuery("page", 1);
        if (page < 1) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "pages count from one: " + page);
        }
        int size = Reads.limit(request, 20, PAGE_CAP);

        JsonObject payload = new JsonObject();
        payload.addProperty("page", page);
        payload.addProperty("page-size", size);
        payload.add("warps", Views.each(Reads.await(playerWarpsOf(api).listPublic(page, size)), Views::playerWarp));
        return Json.ok(payload);
    }

    private static HttpResponse warp(UxmEssentialsApi api, RestRequest request) {
        String name = request.parameter("name");
        return Reads.found(Reads.await(playerWarpsOf(api).get(name)), "player warp named " + name, Views::playerWarp);
    }

    private static HttpResponse owned(UxmEssentialsApi api, RestRequest request) {
        UxmPlayerWarpsQuery query = playerWarpsOf(api);
        UUID ownerId = request.uuidParameter("uuid");

        JsonObject payload = new JsonObject();
        payload.add("warps", Views.each(Reads.await(query.ownedBy(ownerId)), Views::playerWarp));
        payload.addProperty("count", Reads.await(query.count(ownerId)));
        payload.add("limit", Views.number(Reads.await(query.limit(ownerId))));
        return Json.ok(payload);
    }

    private static HttpResponse create(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        return Writes.outcome(writes(actions, request)
                .create(request.uuidParameter("uuid"), body.text("name"), body.location("location")));
    }

    private static HttpResponse relocate(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        return Writes.outcome(writes(actions, request)
                .relocate(body.uuid("actor"), request.parameter("name"), body.location("location")));
    }

    private static HttpResponse rename(ActionsFor actions, RestRequest request) {
        Body body = Body.of(request);
        return Writes.outcome(
                writes(actions, request).rename(body.uuid("actor"), request.parameter("name"), body.text("new-name")));
    }

    private static HttpResponse archive(ActionsFor actions, RestRequest request) {
        return Writes.outcome(actingOn(actions, request, UxmPlayerWarpsActions::archive));
    }

    private static HttpResponse restore(ActionsFor actions, RestRequest request) {
        return Writes.outcome(actingOn(actions, request, UxmPlayerWarpsActions::restore));
    }

    private static HttpResponse delete(ActionsFor actions, RestRequest request) {
        return Writes.outcome(actingOn(actions, request, UxmPlayerWarpsActions::delete));
    }

    private static CompletableFuture<UxmOutcome> actingOn(ActionsFor actions, RestRequest request, WarpVerb verb) {
        return verb.run(writes(actions, request), Body.of(request).uuid("actor"), request.parameter("name"));
    }

    private static UxmPlayerWarpsQuery playerWarpsOf(UxmEssentialsApi api) {
        return Reads.module(api.playerWarps(), "playerwarps");
    }

    private static UxmPlayerWarpsActions writes(ActionsFor actions, RestRequest request) {
        return Reads.module(actions.actingFor(request.caller()).playerWarps(), "playerwarps");
    }

    @FunctionalInterface
    private interface WarpVerb {
        CompletableFuture<UxmOutcome> run(UxmPlayerWarpsActions writes, UUID actorId, String name);
    }
}
