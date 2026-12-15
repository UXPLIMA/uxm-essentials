package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;

import com.google.gson.JsonNull;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmItemworldQuery;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class ItemworldRoutes {

    private ItemworldRoutes() {}

    public static List<Route> of(UxmEssentialsApi api) {
        return List.of(
                Route.of(
                        "GET", PREFIX + "/players/{uuid}/powertools", Scopes.READ, request -> powertools(api, request)),
                Route.of(
                        "GET",
                        PREFIX + "/players/{uuid}/powertools/held",
                        Scopes.READ,
                        request -> inHand(api, request)));
    }

    private static HttpResponse powertools(UxmEssentialsApi api, RestRequest request) {
        UxmItemworldQuery query = itemworld(api);
        return Reads.list(Reads.await(query.powertools(request.uuidParameter("uuid"))), Views::powertool);
    }

    private static HttpResponse inHand(UxmEssentialsApi api, RestRequest request) {
        UxmItemworldQuery query = itemworld(api);
        return Json.ok(Reads.await(query.powertoolInHand(request.uuidParameter("uuid")))
                .map(Views::powertool)
                .orElse(JsonNull.INSTANCE));
    }

    private static UxmItemworldQuery itemworld(UxmEssentialsApi api) {
        return Reads.module(api.itemworld(), "itemworld");
    }
}
