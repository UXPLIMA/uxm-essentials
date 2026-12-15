package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;

import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmSkinQuery;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class SkinRoutes {

    private SkinRoutes() {}

    public static List<Route> of(UxmEssentialsApi api) {
        return List.of(Route.of("GET", PREFIX + "/players/{uuid}/skin", Scopes.READ, request -> skin(api, request)));
    }

    private static HttpResponse skin(UxmEssentialsApi api, RestRequest request) {
        return Reads.found(Reads.await(reads(api).of(request.uuidParameter("uuid"))), "skin", Views::skin);
    }

    private static UxmSkinQuery reads(UxmEssentialsApi api) {
        return Reads.module(api.skin(), "skin");
    }
}
