package com.uxplima.uxmessentials.shared.adapter.outbound.message;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderShield;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.LocaleCatalog;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CatalogMessages implements Messages {

    private final LocaleCatalog catalog;
    private final LocaleResolver locales;

    public CatalogMessages(LocaleCatalog catalog, LocaleResolver locales) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.locales = Objects.requireNonNull(locales, "locales");
    }

    @Override
    public String resolve(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return fill(template(viewer, key), Objects.requireNonNull(placeholders, "placeholders"), true);
    }

    @Override
    public String resolveAsWritten(PlayerRef viewer, MessageKey key, Map<String, String> arguments) {
        return fill(template(viewer, key), Objects.requireNonNull(arguments, "arguments"), false);
    }

    private String template(PlayerRef viewer, MessageKey key) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(key, "key");
        Locale locale = locales.resolve(viewer);
        return catalog.template(locale, key);
    }

    private static final Pattern ARGUMENT = Pattern.compile("\\{([A-Za-z0-9_.-]+)\\}");

    public static String fill(String template, Map<String, String> placeholders) {
        return fill(template, placeholders, true);
    }

    private static String fill(String template, Map<String, String> placeholders, boolean shield) {
        if (template.indexOf('{') < 0) {
            return template;
        }
        Matcher matcher = ARGUMENT.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = placeholders.get(matcher.group(1));
            String inserted = value == null
                    ? matcher.group()
                    : shield ? asValue(value, quoteAround(template, matcher.start())) : TrustedMarkup.strip(value);
            matcher.appendReplacement(out, Matcher.quoteReplacement(inserted));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String asValue(String value, Optional<Character> quote) {
        String written = TrustedMarkup.markup(value).orElseGet(() -> {
            String text = TrustedMarkup.strip(value);
            return quote.map(mark -> asArgument(text, mark)).orElseGet(() -> StyledText.escape(text));
        });
        return PlaceholderShield.shield(written);
    }

    private static String asArgument(String text, char quote) {
        return text.replace("\\", "\\\\").replace(String.valueOf(quote), "\\" + quote);
    }

    private static final Pattern ACTION = Pattern.compile("<(?:click|insert|insertion):", Pattern.CASE_INSENSITIVE);

    private static Optional<Character> quoteAround(String template, int at) {
        int open = template.lastIndexOf('<', at);
        if (open < 0
                || !ACTION.matcher(template).region(open, template.length()).lookingAt()) {
            return Optional.empty();
        }
        char quote = 0;
        for (int i = open; i < at; i++) {
            char c = template.charAt(i);
            if (quote == 0 && c == '>') {
                return Optional.empty();
            }
            if (c == '\\' && quote != 0) {
                i++;
            } else if (quote == 0 && (c == '\'' || c == '"')) {
                quote = c;
            } else if (c == quote) {
                quote = 0;
            }
        }
        return quote == 0 ? Optional.empty() : Optional.of(quote);
    }
}
