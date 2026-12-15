package com.uxplima.uxmessentials.shared.application.hop;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public record HopNotices(String labelTag, Map<HopNotice, MessageKey> keys) {

    public HopNotices {
        Objects.requireNonNull(labelTag, "labelTag");
        Objects.requireNonNull(keys, "keys");
        for (HopNotice notice : HopNotice.values()) {
            if (!keys.containsKey(notice)) {
                throw new IllegalArgumentException("no key for the hop notice " + notice);
            }
        }
        keys = Map.copyOf(new EnumMap<>(keys));
    }

    public MessageKey key(HopNotice notice) {
        return Objects.requireNonNull(keys.get(notice), "key");
    }
}
