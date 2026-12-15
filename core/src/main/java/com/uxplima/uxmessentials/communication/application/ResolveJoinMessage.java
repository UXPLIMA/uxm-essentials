package com.uxplima.uxmessentials.communication.application;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.communication.domain.JoinGroupPolicies;
import com.uxplima.uxmessentials.communication.domain.MessagePolicy;
import com.uxplima.uxmessentials.communication.domain.PlaceholderBindings;
import org.jspecify.annotations.Nullable;

public final class ResolveJoinMessage {

    static final String CHANNEL = "join";
    static final String FIRST_JOIN_CHANNEL = "first-join";

    private final ResolveConnectionMessage engine;
    private final Supplier<JoinGroupPolicies> groupPolicies;
    private final Supplier<MessagePolicy> firstJoinPolicy;

    public ResolveJoinMessage(
            ResolveConnectionMessage engine,
            Supplier<JoinGroupPolicies> groupPolicies,
            Supplier<MessagePolicy> firstJoinPolicy) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.groupPolicies = Objects.requireNonNull(groupPolicies, "groupPolicies");
        this.firstJoinPolicy = Objects.requireNonNull(firstJoinPolicy, "firstJoinPolicy");
    }

    /**
     * The resolved join message for a player of {@code primaryGroup} whose join is the server's first sighting of
     * them when {@code firstJoin} is true. A first join with an authored welcome template renders that welcome
     * instead of the ordinary join line; every other join (and a first join with no welcome authored) falls through
     * to the group's policy.
     */
    public ResolvedMessage resolve(boolean firstJoin, @Nullable String primaryGroup, PlaceholderBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        if (firstJoin) {
            MessagePolicy welcome = firstJoinPolicy.get();
            if (welcome.rendersTemplate()) {
                return engine.resolve(FIRST_JOIN_CHANNEL, welcome, bindings);
            }
        }
        return engine.resolve(CHANNEL, groupPolicies.get().policyFor(primaryGroup), bindings);
    }
}
