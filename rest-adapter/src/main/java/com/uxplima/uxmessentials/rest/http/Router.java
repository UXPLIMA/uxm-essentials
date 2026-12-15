package com.uxplima.uxmessentials.rest.http;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class Router {

    private final List<Route> routes = new ArrayList<>();

    public Router add(Route route) {
        routes.add(Objects.requireNonNull(route, "route"));
        return this;
    }

    public Router addAll(List<Route> more) {
        more.forEach(this::add);
        return this;
    }

    public List<Route> routes() {
        return List.copyOf(routes);
    }

    public Optional<Match> find(HttpRequest request) {
        boolean pathExists = false;
        for (Route route : routes) {
            Optional<Map<String, String>> parameters = route.path().match(request.path());
            if (parameters.isEmpty()) {
                continue;
            }
            pathExists = true;
            if (route.method().equals(request.method())) {
                return Optional.of(new Match(route, new RestRequest(request, parameters.get(), "unauthenticated")));
            }
        }
        if (pathExists) {
            throw new HttpException(HttpStatus.METHOD_NOT_ALLOWED, request.method() + " is not used on that path");
        }
        return Optional.empty();
    }

    public record Match(Route route, RestRequest request) {}
}
