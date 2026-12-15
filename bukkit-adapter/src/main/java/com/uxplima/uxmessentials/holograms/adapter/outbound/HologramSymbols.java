package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record HologramSymbols(Map<String, String> replacements) {

    public HologramSymbols {
        Objects.requireNonNull(replacements, "replacements");
        replacements = Collections.unmodifiableMap(new LinkedHashMap<>(replacements));
    }

    public static HologramSymbols none() {
        return new HologramSymbols(Map.of());
    }

    public static HologramSymbols fromConfig(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        Map<String, String> map = new LinkedHashMap<>();
        for (String token : config.getKeys("symbols")) {
            if (!token.isBlank()) {
                map.put(token, config.getString("symbols." + token, ""));
            }
        }
        return new HologramSymbols(map);
    }

    public String apply(String source) {
        Objects.requireNonNull(source, "source");
        String result = source;
        for (Map.Entry<String, String> replacement : replacements.entrySet()) {
            result = result.replace(replacement.getKey(), replacement.getValue());
        }
        return result;
    }

    public UnaryOperator<String> wrap(UnaryOperator<String> next) {
        Objects.requireNonNull(next, "next");
        if (replacements.isEmpty()) {
            return next;
        }
        return source -> next.apply(apply(source));
    }

    public boolean isEmpty() {
        return replacements.isEmpty();
    }
}
