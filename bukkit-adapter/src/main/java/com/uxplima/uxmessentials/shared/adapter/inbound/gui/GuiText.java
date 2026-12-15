package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.CatalogMessages;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.message.CatalogLine;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GuiText implements com.uxplima.uxmlib.gui.GuiText {

    private final Messages messages;

    public GuiText(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public Component text(PlayerRef viewer, MessageKey key) {
        return text(viewer, key, Map.of());
    }

    public Component text(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        return StyledText.render(messages.resolve(viewer, key, placeholders));
    }

    public Component unprefixedText(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        return StyledText.render(stripBrandPrefix(messages.resolve(viewer, key, placeholders)));
    }

    @Override
    public Component text(Player viewer, String key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(placeholders, "placeholders");
        Reference reference = reference(key);
        PlayerRef who = BukkitRefs.toRef(viewer);
        Map<String, String> engine = trusting(placeholders, GuiText::madeFit);
        String resolved =
                messages.resolve(who, reference.key(), overlay(trusting(reference.arguments(), name -> true), engine));
        if (!PlaceholderApiSupport.hasPlaceholder(resolved)) {
            return StyledText.render(resolved);
        }
        String template = messages.resolveAsWritten(who, reference.key(), reference.arguments());
        String expanded = PlaceholderApiSupport.hasPlaceholder(template)
                ? PlaceholderApiSupport.markupBridge(viewer.getUniqueId()).apply(template)
                : template;
        return StyledText.render(CatalogMessages.fill(expanded, engine));
    }

    private static Map<String, String> trusting(Map<String, String> values, Predicate<String> trusted) {
        return new java.util.AbstractMap<>() {
            @Override
            public @org.jspecify.annotations.Nullable String get(@org.jspecify.annotations.Nullable Object name) {
                String value = values.get(name);
                return value == null || !(name instanceof String named) ? value : marked(named, value);
            }

            @Override
            public java.util.Set<Map.Entry<String, String>> entrySet() {
                Map<String, String> listed = new java.util.LinkedHashMap<>();
                values.forEach((name, value) -> listed.put(name, marked(name, value)));
                return listed.entrySet();
            }

            private String marked(String name, String value) {
                return trusted.test(name) ? TrustedMarkup.of(value) : value;
            }
        };
    }

    private static Reference reference(String key) {
        return CatalogLine.parse("@" + key)
                .map(line -> {
                    String named = line.key();
                    return new Reference(() -> named, line.arguments());
                })
                .orElseGet(() -> new Reference(() -> key, Map.of()));
    }

    private static Map<String, String> overlay(Map<String, String> written, Map<String, String> engine) {
        if (written.isEmpty()) {
            return engine;
        }
        return new java.util.AbstractMap<>() {
            @Override
            public @org.jspecify.annotations.Nullable String get(@org.jspecify.annotations.Nullable Object name) {
                String own = written.get(name);
                return own != null ? own : engine.get(name);
            }

            @Override
            public java.util.Set<Map.Entry<String, String>> entrySet() {
                Map<String, String> listed = new java.util.LinkedHashMap<>(engine);
                listed.putAll(written);
                return listed.entrySet();
            }
        };
    }

    private static final String ARGUMENT = "argument_";

    private static boolean madeFit(String name) {
        return !name.startsWith(ARGUMENT);
    }

    private record Reference(MessageKey key, Map<String, String> arguments) {}

    @Override
    public Component textUnprefixed(Player viewer, String key, Map<String, String> placeholders) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        return unprefixedText(BukkitRefs.toRef(viewer), () -> key, trusting(placeholders, GuiText::madeFit));
    }

    @Override
    public Component render(String raw) {
        Objects.requireNonNull(raw, "raw");
        return StyledText.render(raw);
    }

    private static final java.util.regex.Pattern BRAND_PREFIX =
            java.util.regex.Pattern.compile("^\\s*<(?:tag|etag):'[^']*'>\\s*");

    static String stripBrandPrefix(String source) {
        Objects.requireNonNull(source, "source");
        return BRAND_PREFIX.matcher(source).replaceFirst("");
    }
}
