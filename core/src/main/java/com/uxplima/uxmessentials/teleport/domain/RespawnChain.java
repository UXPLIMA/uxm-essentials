package com.uxplima.uxmessentials.teleport.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.domain.Position;

public record RespawnChain(List<RespawnStep> steps) {

    public RespawnChain {
        Objects.requireNonNull(steps, "steps");
        steps = List.copyOf(steps);
    }

    public static RespawnChain parse(List<String> tokens) {
        Objects.requireNonNull(tokens, "tokens");
        List<RespawnStep> parsed = new ArrayList<>(tokens.size());
        for (String token : tokens) {
            RespawnStep.parse(token).ifPresent(parsed::add);
        }
        return new RespawnChain(parsed);
    }

    public boolean isEmpty() {
        return steps.isEmpty();
    }

    public Optional<Position> resolve(Function<RespawnStep, Optional<Position>> resolver) {
        Objects.requireNonNull(resolver, "resolver");
        for (RespawnStep step : steps) {
            Optional<Position> resolved = resolver.apply(step);
            if (resolved.isPresent()) {
                return resolved;
            }
        }
        return Optional.empty();
    }
}
