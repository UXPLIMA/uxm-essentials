package com.uxplima.uxmessentials.custommenus.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.PlaceholderRegistry;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CustomPlaceholders {

    private static final Pattern TOKEN = Pattern.compile("%([a-zA-Z0-9_]+)%");

    private static final int MAX_DEPTH = 8;

    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private final AtomicReference<Map<String, String>> defs = new AtomicReference<>(Map.of());

    private final PlaceholderRegistry reporting;

    public CustomPlaceholders(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        this.reporting = bindings.placeholders();
        bindings.placeholders().fallback(this::claims, this::resolve);
    }

    public void reload(Map<String, String> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        defs.set(Map.copyOf(definitions));
    }

    private boolean claims(String id) {
        return definitions().containsKey(id);
    }

    private String resolve(String id, MenuContext ctx) {
        String template = definitions().get(id);
        return template == null ? "" : substitute(template, ctx);
    }

    private Map<String, String> definitions() {
        return Objects.requireNonNull(defs.get(), "defs");
    }

    private String substitute(String template, MenuContext ctx) {
        int[] depth = DEPTH.get();
        if (depth[0] >= MAX_DEPTH) {
            return template;
        }
        depth[0]++;
        try {
            Matcher matcher = TOKEN.matcher(template);
            StringBuilder out = new StringBuilder();
            while (matcher.find()) {
                String value = reporting.resolveOrReport(matcher.group(1), ctx).orElse("");
                matcher.appendReplacement(out, Matcher.quoteReplacement(value));
            }
            matcher.appendTail(out);
            return out.toString();
        } finally {
            depth[0]--;
        }
    }
}
