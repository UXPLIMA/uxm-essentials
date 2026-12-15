package com.uxplima.uxmessentials.tablist.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.display.ConditionContext;

public record TablistFormatConfig(List<TablistFormat> formats) {

    public TablistFormatConfig {
        Objects.requireNonNull(formats, "formats");
        formats = List.copyOf(formats);
    }

    public static TablistFormatConfig empty() {
        return new TablistFormatConfig(List.of());
    }

    public Optional<TablistFormat> select(ConditionContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        TablistFormat best = null;
        for (TablistFormat format : formats) {
            if (!format.condition().matches(ctx)) {
                continue;
            }
            if (best == null || format.priority() > best.priority()) {
                best = format;
            }
        }
        return Optional.ofNullable(best);
    }
}
