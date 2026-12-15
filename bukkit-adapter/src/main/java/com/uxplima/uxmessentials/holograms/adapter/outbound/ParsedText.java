package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class ParsedText {

    static final int LIMIT = 4096;

    private final MiniMessage miniMessage;
    private final Map<String, Component> parsed = new ConcurrentHashMap<>();

    ParsedText(MiniMessage miniMessage) {
        this.miniMessage = Objects.requireNonNull(miniMessage, "miniMessage");
    }

    Component parse(String source, TagResolver tags) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(tags, "tags");
        if (tags != TagResolver.empty()) {
            return miniMessage.deserialize(source, tags);
        }
        Component known = parsed.get(source);
        if (known != null) {
            return known;
        }
        Component fresh = miniMessage.deserialize(source, tags);
        if (parsed.size() >= LIMIT) {
            parsed.clear();
        }
        Component raced = parsed.putIfAbsent(source, fresh);
        return raced == null ? fresh : raced;
    }
}
