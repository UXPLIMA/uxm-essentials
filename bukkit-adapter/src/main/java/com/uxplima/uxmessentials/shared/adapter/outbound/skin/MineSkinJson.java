package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class MineSkinJson {

    private MineSkinJson() {}

    static Optional<SignedSkin> skin(String body) {
        Optional<JsonObject> root = object(body);
        if (root.isEmpty()) {
            return Optional.empty();
        }
        return texture(root.get()).flatMap(MineSkinJson::fromTexture);
    }

    static Optional<String> jobId(String body) {
        Optional<JsonObject> root = object(body);
        if (root.isEmpty()) {
            return Optional.empty();
        }
        JsonObject job = child(root.get(), "job");
        JsonObject holder = (job != null) ? job : root.get();
        String id = string(holder, "id");
        if (id == null) {
            id = string(holder, "uuid");
        }
        return (id == null || id.isBlank()) ? Optional.empty() : Optional.of(id);
    }

    private static Optional<JsonObject> texture(JsonObject root) {
        JsonObject skin = child(root, "skin");
        if (skin != null) {
            Optional<JsonObject> underSkin = textureAtRoot(skin);
            if (underSkin.isPresent()) {
                return underSkin;
            }
        }
        return textureAtRoot(root);
    }

    private static Optional<JsonObject> textureAtRoot(JsonObject root) {
        JsonObject data = child(root, "data");
        Optional<JsonObject> underData =
                (data == null) ? Optional.empty() : Optional.ofNullable(child(data, "texture"));
        if (underData.isPresent()) {
            return underData;
        }
        JsonObject texture = child(root, "texture");
        if (texture == null) {
            return Optional.empty();
        }
        JsonObject nested = child(texture, "data");
        return Optional.of(nested != null ? nested : texture);
    }

    private static Optional<SignedSkin> fromTexture(JsonObject texture) {
        String value = string(texture, "value");
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String signature = string(texture, "signature");
        String signed = (signature == null || signature.isBlank()) ? null : signature;
        return Optional.of(new SignedSkin(new SkinTexture(value, signed), slim(texture)));
    }

    private static boolean slim(JsonObject texture) {
        String variant = string(texture, "variant");
        return "slim".equalsIgnoreCase(variant);
    }

    private static @Nullable JsonObject child(JsonObject parent, String name) {
        JsonElement element = parent.get(name);
        return (element != null && element.isJsonObject()) ? element.getAsJsonObject() : null;
    }

    private static @Nullable String string(JsonObject parent, String name) {
        JsonElement element = parent.get(name);
        return (element != null && element.isJsonPrimitive()) ? element.getAsString() : null;
    }

    private static Optional<JsonObject> object(String body) {
        try {
            JsonElement parsed = JsonParser.parseString(body);
            return parsed.isJsonObject() ? Optional.of(parsed.getAsJsonObject()) : Optional.empty();
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }
}
