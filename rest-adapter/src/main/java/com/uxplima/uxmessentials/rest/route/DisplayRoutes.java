package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;

import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;

public final class DisplayRoutes {

    private DisplayRoutes() {}

    public static List<Route> of(ActionsFor actions) {
        return List.of(
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/tablist/refresh",
                        Scopes.WRITE,
                        request -> tablist(actions, request)),
                Route.of(
                        "POST",
                        PREFIX + "/players/{uuid}/nametag/refresh",
                        Scopes.WRITE,
                        request -> nametag(actions, request)));
    }

    private static HttpResponse tablist(ActionsFor actions, RestRequest request) {
        return Writes.outcome(Reads.module(actions.actingFor(request.caller()).tablist(), "tablist")
                .refresh(request.uuidParameter("uuid")));
    }

    private static HttpResponse nametag(ActionsFor actions, RestRequest request) {
        return Writes.outcome(Reads.module(actions.actingFor(request.caller()).nametags(), "nametags")
                .refresh(request.uuidParameter("uuid")));
    }
}
