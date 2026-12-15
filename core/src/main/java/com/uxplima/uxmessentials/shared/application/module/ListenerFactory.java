package com.uxplima.uxmessentials.shared.application.module;

import java.util.Objects;
import java.util.function.Function;

public record ListenerFactory(Function<ModuleContext, Object> factory) {

    public ListenerFactory {
        Objects.requireNonNull(factory, "factory");
    }

    public Object create(ModuleContext ctx) {
        return factory.apply(Objects.requireNonNull(ctx, "ctx"));
    }
}
