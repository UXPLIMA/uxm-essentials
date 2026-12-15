package com.uxplima.uxmessentials.communication.domain;

import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record JoinGroupPolicies(Map<String, MessagePolicy> byGroup, MessagePolicy defaultPolicy) {

    public JoinGroupPolicies {
        byGroup = Map.copyOf(Objects.requireNonNull(byGroup, "byGroup"));
        Objects.requireNonNull(defaultPolicy, "defaultPolicy");
    }

    public static JoinGroupPolicies ofDefault(MessagePolicy defaultPolicy) {
        return new JoinGroupPolicies(Map.of(), defaultPolicy);
    }

    public MessagePolicy policyFor(@Nullable String group) {
        if (group == null || group.isBlank()) {
            return defaultPolicy;
        }
        MessagePolicy direct = byGroup.get(group);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, MessagePolicy> override : byGroup.entrySet()) {
            if (override.getKey().equalsIgnoreCase(group)) {
                return override.getValue();
            }
        }
        return defaultPolicy;
    }
}
