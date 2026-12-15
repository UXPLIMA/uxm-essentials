package com.uxplima.uxmessentials.rest.route;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.uxplima.uxmessentials.api.view.UxmGameMode;
import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.rest.http.HttpException;
import com.uxplima.uxmessentials.rest.http.HttpStatus;
import com.uxplima.uxmessentials.rest.http.Json;
import com.uxplima.uxmessentials.rest.http.RestRequest;

public record Body(JsonObject json) {

    public Body {
        Objects.requireNonNull(json, "json");
    }

    public static Body of(RestRequest request) {
        return new Body(Json.parse(request.http().body()));
    }

    public Body only(String... fields) {
        List<String> known = List.of(fields);
        for (String field : json.keySet()) {
            if (!known.contains(field)) {
                throw new HttpException(
                        HttpStatus.BAD_REQUEST,
                        "unknown field " + field + ": this route reads " + String.join(", ", known));
            }
        }
        return this;
    }

    public String text(String name) {
        String value = present(name).getAsString();
        if (value.isBlank()) {
            throw bad(name, "must not be blank");
        }
        return value;
    }

    public Optional<String> optionalText(String name) {
        return has(name) ? Optional.of(text(name)) : Optional.empty();
    }

    public BigDecimal decimal(String name) {
        JsonElement value = present(name);
        try {
            return value.getAsBigDecimal();
        } catch (NumberFormatException | UnsupportedOperationException | IllegalStateException notANumber) {
            throw bad(name, "must be a number");
        }
    }

    public BigDecimal amount(String name) {
        BigDecimal amount = decimal(name);
        if (amount.signum() < 0) {
            throw bad(name, "must not be negative");
        }
        return amount;
    }

    public float number(String name) {
        return decimal(name).floatValue();
    }

    public int integer(String name, int fallback) {
        return has(name) ? decimal(name).intValue() : fallback;
    }

    public boolean flag(String name, boolean fallback) {
        if (!has(name)) {
            return fallback;
        }
        JsonElement value = present(name);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw bad(name, "must be true or false");
        }
        return value.getAsBoolean();
    }

    public UUID uuid(String name) {
        String raw = text(name);
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException notAUuid) {
            throw bad(name, "must be a uuid: " + raw);
        }
    }

    public Optional<Duration> seconds(String name) {
        if (!has(name)) {
            return Optional.empty();
        }
        long value = decimal(name).longValue();
        if (value < 1) {
            throw bad(name, "must be at least one second");
        }
        return Optional.of(Duration.ofSeconds(value));
    }

    public UxmGameMode gameMode(String name) {
        String raw = text(name);
        try {
            return UxmGameMode.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw bad(name, "must be one of survival, creative, adventure, spectator");
        }
    }

    public UxmLocation location(String name) {
        JsonElement value = present(name);
        if (!value.isJsonObject()) {
            throw bad(name, "must be an object with world, x, y and z");
        }
        Body place = new Body(value.getAsJsonObject());
        return new UxmLocation(
                place.text("world"),
                place.decimal("x").doubleValue(),
                place.decimal("y").doubleValue(),
                place.decimal("z").doubleValue(),
                place.has("yaw") ? place.number("yaw") : 0f,
                place.has("pitch") ? place.number("pitch") : 0f);
    }

    public boolean has(String name) {
        return json.has(name) && !json.get(name).isJsonNull();
    }

    private JsonElement present(String name) {
        if (!has(name)) {
            throw bad(name, "is required");
        }
        return json.get(name);
    }

    private static HttpException bad(String field, String what) {
        return new HttpException(HttpStatus.BAD_REQUEST, field + " " + what);
    }
}
