package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.action.UxmVanishActions;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmVanishQuery;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;

public final class VanishRoutes {

    private VanishRoutes() {}

    public static List<Route> of(UxmEssentialsApi api, ActionsFor actions) {
        return List.of(
                Route.of("GET", PREFIX + "/vanish", Scopes.READ, request -> vanished(api)),
                Route.of("GET", PREFIX + "/players/{uuid}/vanish", Scopes.READ, request -> vanish(api, request)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/vanish",
                        Scopes.WRITE,
                        request -> setVanished(actions, request)));
    }

    private static HttpResponse vanish(UxmEssentialsApi api, RestRequest request) {
        UxmVanishQuery query = Reads.module(api.vanish(), "vanish");
        UUID playerId = request.uuidParameter("uuid");

        JsonObject payload = new JsonObject();
        payload.addProperty("player-id", playerId.toString());
        payload.addProperty("vanished", query.isVanished(playerId));
        payload.addProperty("level", query.levelOf(playerId));
        Reads.uuidQuery(request, "viewer")
                .ifPresent(viewer -> payload.addProperty("visible-to-viewer", query.canSee(viewer, playerId)));
        return Json.ok(payload);
    }

    private static HttpResponse vanished(UxmEssentialsApi api) {
        JsonArray ids = new JsonArray();
        Reads.module(api.vanish(), "vanish").vanished().forEach(id -> ids.add(id.toString()));
        return Json.ok(ids);
    }

    private static HttpResponse setVanished(ActionsFor actions, RestRequest request) {
        return Writes.outcome(writes(actions, request)
                .setVanished(request.uuidParameter("uuid"), Body.of(request).flag("vanished", true)));
    }

    private static UxmVanishActions writes(ActionsFor actions, RestRequest request) {
        return Reads.module(actions.actingFor(request.caller()).vanish(), "vanish");
    }
}
