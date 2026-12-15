package com.uxplima.uxmessentials.communication.application;

import java.util.Objects;

import com.uxplima.uxmessentials.communication.application.port.RandomSource;
import com.uxplima.uxmessentials.communication.application.port.SequenceCounter;
import com.uxplima.uxmessentials.communication.domain.MessagePolicy;
import com.uxplima.uxmessentials.communication.domain.Ordering;
import com.uxplima.uxmessentials.communication.domain.PlaceholderBindings;

public final class ResolveConnectionMessage {

    private final SequenceCounter counters;
    private final RandomSource random;

    public ResolveConnectionMessage(SequenceCounter counters, RandomSource random) {
        this.counters = Objects.requireNonNull(counters, "counters");
        this.random = Objects.requireNonNull(random, "random");
    }

    public ResolvedMessage resolve(String channel, MessagePolicy policy, PlaceholderBindings bindings) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(bindings, "bindings");
        if (policy.suppressesVanilla() && !policy.rendersTemplate()) {
            return ResolvedMessage.suppress();
        }
        if (!policy.rendersTemplate()) {
            return ResolvedMessage.keepVanilla();
        }
        return policy.select(selectionIndex(channel, policy))
                .map(bindings::apply)
                .map(ResolvedMessage::render)
                .orElseGet(ResolvedMessage::keepVanilla);
    }

    private int selectionIndex(String channel, MessagePolicy policy) {
        return policy.ordering() == Ordering.SEQUENTIAL
                ? counters.next(channel)
                : random.nextBounded(Math.max(1, policy.templateCount()));
    }
}
