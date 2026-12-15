package com.uxplima.uxmessentials.shared.adapter.outbound.serverlinks;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.ServerLinks;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ServerLinkSpec(
        ServerLinks.@Nullable Type type, @Nullable String label, URI url) {

    public ServerLinkSpec(ServerLinks.@Nullable Type type, @Nullable String label, URI url) {
        this.url = Objects.requireNonNull(url, "url");
        if ((type == null) == (label == null)) {
            throw new IllegalArgumentException("exactly one of type or label must be set");
        }
        this.type = type;
        this.label = label;
    }

    public static Optional<ServerLinkSpec> parse(@Nullable String type, @Nullable String label, @Nullable String url) {
        Optional<URI> parsedUrl = parseUrl(url);
        if (parsedUrl.isEmpty()) {
            return Optional.empty();
        }
        URI destination = parsedUrl.get();
        Optional<ServerLinks.Type> parsedType = parseType(type);
        if (parsedType.isPresent()) {
            return Optional.of(new ServerLinkSpec(parsedType.get(), null, destination));
        }
        if (label != null && !label.isBlank()) {
            return Optional.of(new ServerLinkSpec(null, label.strip(), destination));
        }
        return Optional.empty();
    }

    private static Optional<ServerLinks.Type> parseType(@Nullable String type) {
        if (type == null || type.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(ServerLinks.Type.valueOf(type.strip().toUpperCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }

    private static Optional<URI> parseUrl(@Nullable String url) {
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        try {
            URI uri = new URI(url.strip());
            return uri.isAbsolute() ? Optional.of(uri) : Optional.empty();
        } catch (URISyntaxException malformed) {
            return Optional.empty();
        }
    }

    public String describe() {
        return type != null ? type.name() : "\"" + label + "\"";
    }
}
