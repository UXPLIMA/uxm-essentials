package com.uxplima.uxmessentials.rest.route;

import static com.uxplima.uxmessentials.rest.Routes.PREFIX;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmGuardQuery;
import com.uxplima.uxmessentials.api.query.UxmRegionsQuery;
import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.rest.auth.Scopes;
import com.uxplima.uxmessentials.rest.http.HttpException;
import com.uxplima.uxmessentials.rest.http.HttpResponse;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;
import com.uxplima.uxmessentials.rest.http.Route;
import com.uxplima.uxmessentials.rest.view.Views;

public final class RegionsRoutes {

    private RegionsRoutes() {}

    public static List<Route> of(UxmEssentialsApi api) {
        return List.of(
                Route.of("GET", PREFIX + "/regions", Scopes.READ, request -> support(api)),
                Route.of("GET", PREFIX + "/worlds/{name}/regions", Scopes.READ, request -> regions(api, request)),
                Route.of("GET", PREFIX + "/worlds/{name}/regions/{id}", Scopes.READ, request -> region(api, request)),
                Route.of("GET", PREFIX + "/worlds/{name}/guard/check", Scopes.READ, request -> check(api, request)));
    }

    private static HttpResponse support(UxmEssentialsApi api) {
        JsonObject payload = Json.object();
        payload.addProperty("available", reads(api).available());
        return Json.ok(payload);
    }

    private static HttpResponse regions(UxmEssentialsApi api, RestRequest request) {
        String world = request.parameter("name");
        Optional<UxmLocation> point = point(request, world);
        UxmRegionsQuery regions = reads(api);
        return Reads.list(
                point.map(where -> Reads.await(regions.at(where))).orElseGet(() -> Reads.await(regions.in(world))),
                Views::region);
    }

    private static HttpResponse region(UxmEssentialsApi api, RestRequest request) {
        return Json.ok(Reads.await(reads(api).region(request.parameter("name"), request.parameter("id")))
                .map(Views::region)
                .orElse(JsonNull.INSTANCE));
    }

    private static HttpResponse check(UxmEssentialsApi api, RestRequest request) {
        String world = request.parameter("name");
        String action = request.http()
                .queryParam("action")
                .orElseThrow(() -> new HttpException(HttpStatus.BAD_REQUEST, "action is required"));
        UxmLocation where = point(request, world)
                .orElseThrow(() -> new HttpException(HttpStatus.BAD_REQUEST, "x, y and z are required"));
        UxmGuardQuery guard = Reads.module(api.guard(), "guard");
        if (!guard.isAction(action)) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "unknown action: " + action);
        }
        Optional<String> player = request.http().queryParam("player");
        boolean allowed;
        if (player.isPresent()) {
            UUID id;
            try {
                id = UUID.fromString(player.get());
            } catch (IllegalArgumentException notAUuid) {
                throw new HttpException(HttpStatus.BAD_REQUEST, "not a player uuid: " + player.get());
            }
            allowed = guard.allowed(id, action, where);
        } else {
            allowed = guard.allowedWorld(action, where);
        }
        JsonObject payload = Json.object();
        payload.addProperty("action", action);
        payload.addProperty("allowed", allowed);
        return Json.ok(payload);
    }

    private static Optional<UxmLocation> point(RestRequest request, String world) {
        Optional<String> x = request.http().queryParam("x");
        Optional<String> y = request.http().queryParam("y");
        Optional<String> z = request.http().queryParam("z");
        if (x.isEmpty() && y.isEmpty() && z.isEmpty()) {
            return Optional.empty();
        }
        if (x.isEmpty() || y.isEmpty() || z.isEmpty()) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "a point needs all three of x, y and z");
        }
        return Optional.of(
                new UxmLocation(world, number(x.orElseThrow()), number(y.orElseThrow()), number(z.orElseThrow())));
    }

    private static double number(String raw) {
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException notANumber) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "not a coordinate: " + raw);
        }
    }

    private static UxmRegionsQuery reads(UxmEssentialsApi api) {
        return Reads.module(api.regions(), "guard");
    }
}
