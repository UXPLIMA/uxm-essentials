package com.uxplima.uxmessentials.rest.http;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record RestRequest(HttpRequest http, Map<String, String> parameters, String caller) {

    public RestRequest {
        Objects.requireNonNull(http, "http");
        parameters = Map.copyOf(Objects.requireNonNull(parameters, "parameters"));
        Objects.requireNonNull(caller, "caller");
    }

    public RestRequest withCaller(String name) {
        return new RestRequest(http, parameters, name);
    }

    public String parameter(String name) {
        String value = parameters.get(name);
        if (value == null) {
            throw new IllegalStateException("no path parameter named " + name + " on this route");
        }
        return value;
    }

    public UUID uuidParameter(String name) {
        String raw = parameter(name);
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException notAUuid) {
            throw new HttpException(HttpStatus.BAD_REQUEST, name + " is not a uuid: " + raw);
        }
    }

    public int intParameter(String name) {
        String raw = parameter(name);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException notANumber) {
            throw new HttpException(HttpStatus.BAD_REQUEST, name + " is not a number: " + raw);
        }
    }

    public int intQuery(String name, int fallback) {
        Optional<String> raw = http.queryParam(name);
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.get());
        } catch (NumberFormatException notANumber) {
            throw new HttpException(HttpStatus.BAD_REQUEST, name + " is not a number: " + raw.get());
        }
    }
}
