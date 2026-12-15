package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.action.UxmKitActions;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmKitsQuery;
import com.uxplima.uxmessentials.api.view.UxmKit;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class KitsRoutes {

    private KitsRoutes() {}

    public static List<Route> of(UxmEssentialsApi api, ActionsFor actions) {
        return List.of(
                Route.of("GET", PREFIX + "/kits", Scopes.READ, request -> kits(api)),
                Route.of("GET", PREFIX + "/kits/{id}", Scopes.READ, request -> kit(api, request)),
                Route.of("GET", PREFIX + "/players/{uuid}/kits", Scopes.READ, request -> forPlayer(api, request)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/kits/{id}/give",
                        Scopes.WRITE,
                        request -> give(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/kits/{id}/claim",
                        Scopes.WRITE,
                        request -> claim(actions, request)));
    }

    private static HttpResponse give(ActionsFor actions, RestRequest request) {
        return Writes.outcome(writes(actions, request).give(request.uuidParameter("uuid"), request.parameter("id")));
    }

    private static HttpResponse claim(ActionsFor actions, RestRequest request) {
        return Writes.outcome(writes(actions, request).claim(request.uuidParameter("uuid"), request.parameter("id")));
    }

    private static UxmKitActions writes(ActionsFor actions, RestRequest request) {
        return Reads.module(actions.actingFor(request.caller()).kits(), "kits");
    }

    private static HttpResponse kits(UxmEssentialsApi api) {
        return Reads.list(kitsOf(api).list(), Views::kit);
    }

    private static HttpResponse kit(UxmEssentialsApi api, RestRequest request) {
        String id = request.parameter("id");
        return Reads.found(kitsOf(api).get(id), "kit named " + id, Views::kit);
    }

    private static HttpResponse forPlayer(UxmEssentialsApi api, RestRequest request) {
        UxmKitsQuery kits = kitsOf(api);
        UUID playerId = request.uuidParameter("uuid");

        List<UxmKit> catalogue = kits.list();
        List<Pending> pending = new ArrayList<>();
        for (UxmKit kit : catalogue) {
            pending.add(
                    new Pending(kit, kits.canClaim(playerId, kit.id()), kits.cooldownRemaining(playerId, kit.id())));
        }

        JsonArray answer = new JsonArray();
        pending.forEach(one -> answer.add(one.render()));
        return Json.ok(answer);
    }

    private static UxmKitsQuery kitsOf(UxmEssentialsApi api) {
        return Reads.module(api.kits(), "kits");
    }

    private record Pending(
            UxmKit kit, CompletableFuture<Boolean> claimable, CompletableFuture<Optional<Duration>> cooldown) {

        private JsonObject render() {
            JsonObject json = Views.kit(kit).getAsJsonObject();
            json.addProperty("can-claim", Reads.await(claimable));
            json.add(
                    "cooldown-remaining-seconds",
                    Views.number(Reads.await(cooldown).map(Duration::toSeconds)));
            return json;
        }
    }
}
