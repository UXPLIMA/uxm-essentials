package com.uxplima.uxmessentials.communication.application;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.communication.domain.MessagePolicy;
import com.uxplima.uxmessentials.communication.domain.PlaceholderBindings;

public final class ResolveQuitMessage {

    static final String CHANNEL = "quit";

    private final ResolveConnectionMessage engine;
    private final Supplier<MessagePolicy> policy;

    public ResolveQuitMessage(ResolveConnectionMessage engine, Supplier<MessagePolicy> policy) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    public ResolvedMessage resolve(PlaceholderBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        return engine.resolve(CHANNEL, policy.get(), bindings);
    }
}
