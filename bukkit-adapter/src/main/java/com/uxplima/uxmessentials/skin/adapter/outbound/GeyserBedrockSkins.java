package com.uxplima.uxmessentials.skin.adapter.outbound;

import java.net.URI;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HttpFetcher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.application.port.BedrockSkins;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class GeyserBedrockSkins implements BedrockSkins {

    public static final String SKIN_ENDPOINT = "https://api.geysermc.org/v2/skin/";

    private final XuidLookup xuids;
    private final HttpFetcher fetcher;
    private final Logger log;
    private final int retries;
    private final BooleanSupplier available;
    private final Function<UUID, Optional<PlayerRef>> links;

    public GeyserBedrockSkins(
            XuidLookup xuids,
            HttpFetcher fetcher,
            Logger log,
            int retries,
            BooleanSupplier available,
            Function<UUID, Optional<PlayerRef>> links) {
        this.xuids = Objects.requireNonNull(xuids, "xuids");
        this.fetcher = Objects.requireNonNull(fetcher, "fetcher");
        this.log = Objects.requireNonNull(log, "log");
        if (retries < 0) {
            throw new IllegalArgumentException("retries must not be negative: " + retries);
        }
        this.retries = retries;
        this.available = Objects.requireNonNull(available, "available");
        this.links = Objects.requireNonNull(links, "links");
    }

    @Override
    public Optional<SkinTexture> byPlayer(UUID player) {
        Objects.requireNonNull(player, "player");
        if (!available.getAsBoolean()) {
            return Optional.empty();
        }
        return xuids.xuidOf(player).flatMap(this::fetch);
    }

    @Override
    public boolean available() {
        return available.getAsBoolean();
    }

    @Override
    public Optional<PlayerRef> linkedJava(UUID player) {
        return links.apply(Objects.requireNonNull(player, "player"));
    }

    @Override
    public boolean isBedrock(UUID player) {
        return xuids.xuidOf(Objects.requireNonNull(player, "player")).isPresent();
    }

    private Optional<SkinTexture> fetch(String xuid) {
        URI uri = URI.create(SKIN_ENDPOINT + xuid);
        for (int attempt = 0; attempt <= retries; attempt++) {
            Optional<String> body = fetcher.get(uri);
            if (body.isPresent()) {
                Optional<SkinTexture> texture = parse(body.get());
                if (texture.isPresent()) {
                    return texture;
                }
                return Optional.empty();
            }
        }
        log.warn("skin: the Geyser skin lookup for xuid {} failed after {} attempts", xuid, retries + 1);
        return Optional.empty();
    }

    private Optional<SkinTexture> parse(String body) {
        try {
            JsonElement root = JsonParser.parseString(body);
            if (!root.isJsonObject()) {
                return Optional.empty();
            }
            JsonObject object = root.getAsJsonObject();
            String value = string(object, "value");
            if (value == null || value.isBlank()) {
                return Optional.empty();
            }
            String signature = string(object, "signature");
            return Optional.of(new SkinTexture(value, signature == null || signature.isBlank() ? null : signature));
        } catch (RuntimeException malformed) {
            log.warn("skin: a Geyser skin response could not be read ({})", malformed.toString());
            return Optional.empty();
        }
    }

    private static @Nullable String string(JsonObject parent, String name) {
        JsonElement element = parent.get(name);
        return element == null || !element.isJsonPrimitive() ? null : element.getAsString();
    }

    @FunctionalInterface
    public interface XuidLookup {

        Optional<String> xuidOf(UUID player);

        static XuidLookup of(Function<UUID, Optional<String>> lookup) {
            Objects.requireNonNull(lookup, "lookup");
            return lookup::apply;
        }
    }
}
