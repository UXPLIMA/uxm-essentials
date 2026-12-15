package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmCommandControlQuery;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpException;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class CommandControlRoutes {

    private CommandControlRoutes() {}

    public static List<Route> of(UxmEssentialsApi api) {
        return List.of(
                Route.of("GET", PREFIX + "/players/{uuid}/command-check", Scopes.READ, request -> check(api, request)));
    }

    private static HttpResponse check(UxmEssentialsApi api, RestRequest request) {
        UxmCommandControlQuery query = Reads.module(api.commandControl(), "commandcontrol");
        UUID playerId = request.uuidParameter("uuid");
        return Reads.found(
                Reads.await(query.check(playerId, command(request))),
                "player online to check a command for",
                Views::commandCheck);
    }

    private static String command(RestRequest request) {
        String asked = request.http()
                .queryParam("command")
                .orElseThrow(() -> new HttpException(
                        HttpStatus.BAD_REQUEST, "pass the command to check as ?command=, for example ?command=fly"));
        if (asked.isBlank()) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "command must not be blank");
        }
        return asked;
    }
}
