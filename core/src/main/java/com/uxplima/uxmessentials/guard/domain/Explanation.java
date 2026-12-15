package com.uxplima.uxmessentials.guard.domain;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record Explanation(Verdict verdict, List<Step> steps, boolean lockedWorld) {

    public Explanation {
        Objects.requireNonNull(verdict, "verdict");
        steps = List.copyOf(Objects.requireNonNull(steps, "steps"));
    }

    public record Step(
            RegionKey region,
            int priority,
            @Nullable RoleName role,
            @Nullable ActionId node,
            @Nullable Rule rule,
            Verdict result,
            boolean decisive,
            String origin) {

        public Step {
            Objects.requireNonNull(region, "region");
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(origin, "origin");
        }
    }
}
