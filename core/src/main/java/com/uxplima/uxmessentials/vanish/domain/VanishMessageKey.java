package com.uxplima.uxmessentials.vanish.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum VanishMessageKey implements MessageKey {
    VANISH_ON("vanish.on"),
    VANISH_OFF("vanish.off"),

    VANISH_OTHER_ON("vanish.other-on"),
    VANISH_OTHER_OFF("vanish.other-off"),

    VANISH_LIST("vanish.list"),
    VANISH_LIST_EMPTY("vanish.list-empty"),

    VANISH_PICKUP_ON("vanish.pickup-on"),
    VANISH_PICKUP_OFF("vanish.pickup-off"),

    VANISH_ACTIONBAR("vanish.actionbar"),

    VANISH_FAKE_QUIT("vanish.fake-quit"),
    VANISH_FAKE_JOIN("vanish.fake-join");

    private final String key;

    VanishMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
