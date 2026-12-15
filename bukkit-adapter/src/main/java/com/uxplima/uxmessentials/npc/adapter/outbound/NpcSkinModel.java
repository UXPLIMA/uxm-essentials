package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class NpcSkinModel {

    private static final String MODEL = "model";
    private static final String SLIM = "slim";

    private NpcSkinModel() {}

    static Optional<String> slimTexture(String textureValue) {
        try {
            String json = new String(Base64.getDecoder().decode(textureValue), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonObject textures = root.getAsJsonObject("textures");
            JsonObject skin = textures == null ? null : textures.getAsJsonObject("SKIN");
            if (skin == null) {
                return Optional.empty();
            }
            JsonObject metadata = skin.getAsJsonObject("metadata");
            if (metadata != null
                    && metadata.has(MODEL)
                    && SLIM.equals(metadata.get(MODEL).getAsString())) {
                return Optional.empty();
            }
            if (metadata == null) {
                metadata = new JsonObject();
                skin.add("metadata", metadata);
            }
            metadata.addProperty(MODEL, SLIM);
            return Optional.of(
                    Base64.getEncoder().encodeToString(root.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }
}
