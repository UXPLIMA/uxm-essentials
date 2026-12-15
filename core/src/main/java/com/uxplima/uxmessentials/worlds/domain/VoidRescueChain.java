package com.uxplima.uxmessentials.worlds.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.domain.Position;

public record VoidRescueChain(List<VoidRescueStep> steps) {

    private static final String SEPARATOR = ";";

    public VoidRescueChain {
        Objects.requireNonNull(steps, "steps");
        steps = List.copyOf(steps);
    }

    public static VoidRescueChain none() {
        return new VoidRescueChain(List.of());
    }

    public static Optional<VoidRescueChain> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        if (raw.isBlank()) {
            return Optional.of(none());
        }
        List<VoidRescueStep> parsed = new ArrayList<>();
        for (String token : raw.split(SEPARATOR, -1)) {
            Optional<VoidRescueStep> step = VoidRescueStep.parse(token);
            if (step.isEmpty()) {
                return Optional.empty();
            }
            parsed.add(step.get());
        }
        return Optional.of(new VoidRescueChain(parsed));
    }

    public String encode() {
        return String.join(SEPARATOR, steps.stream().map(VoidRescueStep::encode).toList());
    }

    public boolean isEmpty() {
        return steps.isEmpty();
    }

    public Optional<Position> resolve(Function<VoidRescueStep, Optional<Position>> resolver) {
        Objects.requireNonNull(resolver, "resolver");
        for (VoidRescueStep step : steps) {
            Optional<Position> resolved = resolver.apply(step);
            if (resolved.isPresent()) {
                return resolved;
            }
        }
        return Optional.empty();
    }
}
