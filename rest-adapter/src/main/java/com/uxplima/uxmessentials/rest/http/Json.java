package com.uxplima.uxmessentials.rest.http;

import java.util.Objects;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;

public final class Json {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private Json() {}

    public static JsonObject object() {
        return new JsonObject();
    }

    public static HttpResponse ok(JsonElement payload) {
        JsonObject envelope = new JsonObject();
        envelope.addProperty("ok", true);
        envelope.add("data", Objects.requireNonNull(payload, "payload"));
        return HttpResponse.json(HttpStatus.OK, GSON.toJson(envelope));
    }

    public static HttpResponse done() {
        JsonObject envelope = new JsonObject();
        envelope.addProperty("ok", true);
        return HttpResponse.json(HttpStatus.OK, GSON.toJson(envelope));
    }

    public static HttpResponse refused(String code, String message) {
        return HttpResponse.json(HttpStatus.OK, GSON.toJson(failureBody(code, message)));
    }

    public static HttpResponse error(int status, String code, String message) {
        return HttpResponse.json(status, GSON.toJson(failureBody(code, message)));
    }

    public static HttpResponse error(int status, String code, String message, String header, String value) {
        return HttpResponse.json(status, GSON.toJson(failureBody(code, message)), header, value);
    }

    public static String write(JsonElement element) {
        return GSON.toJson(Objects.requireNonNull(element, "element"));
    }

    public static JsonObject parse(String body) {
        if (body.isBlank()) {
            return new JsonObject();
        }
        try {
            JsonElement parsed = GSON.fromJson(body, JsonElement.class);
            if (parsed == null || !parsed.isJsonObject()) {
                throw new HttpException(HttpStatus.BAD_REQUEST, "the body must be a JSON object");
            }
            return parsed.getAsJsonObject();
        } catch (JsonSyntaxException malformed) {
            throw new HttpException(HttpStatus.BAD_REQUEST, "the body is not valid JSON");
        }
    }

    private static JsonObject failureBody(String code, String message) {
        JsonObject envelope = new JsonObject();
        envelope.addProperty("ok", false);
        envelope.addProperty("code", Objects.requireNonNull(code, "code"));
        envelope.addProperty("message", Objects.requireNonNull(message, "message"));
        return envelope;
    }
}
