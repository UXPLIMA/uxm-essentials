package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ChatPlaceholderExpander {

    String expand(UUID who, String text);

    default String expandRelational(UUID reader, UUID speaker, String text) {
        return text;
    }

    static ChatPlaceholderExpander identity() {
        return (who, text) -> text;
    }

    static ChatPlaceholderExpander create() {
        if (!PlaceholderApiSupport.isPresent()) {
            return identity();
        }
        return new ChatPlaceholderExpander() {
            @Override
            public String expand(UUID who, String text) {
                Objects.requireNonNull(who, "who");
                Objects.requireNonNull(text, "text");
                return PlaceholderApiSupport.markupBridge(who).apply(text);
            }

            @Override
            public String expandRelational(UUID reader, UUID speaker, String text) {
                Objects.requireNonNull(text, "text");
                return PlaceholderApiSupport.relationalMarkupBridge(reader, speaker)
                        .apply(text);
            }
        };
    }
}
