package com.uxplima.uxmessentials.nametags.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.display.ConditionContext;

public record NametagConfig(List<NametagFormat> formats) {

    public NametagConfig {
        Objects.requireNonNull(formats, "formats");
        formats = List.copyOf(formats);
    }

    public static NametagConfig empty() {
        return new NametagConfig(List.of());
    }

    public Optional<NametagFormat> select(ConditionContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        NametagFormat best = null;
        for (NametagFormat format : formats) {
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
