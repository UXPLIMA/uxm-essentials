package com.uxplima.uxmessentials.skin.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum SkinMessageKey implements MessageKey {
    SKIN_APPLIED("skin.applied"),
    SKIN_CLEARED("skin.cleared"),
    SKIN_NOTHING_TO_CLEAR("skin.nothing-to-clear"),
    SKIN_UPDATED("skin.updated"),
    SKIN_NOTHING_STORED("skin.nothing-stored"),
    SKIN_WORKING("skin.working"),

    SKIN_SOURCE_DISABLED("skin.source-disabled"),
    SKIN_BLOCKED("skin.blocked"),
    SKIN_URL_NOT_ALLOWED("skin.url-not-allowed"),
    SKIN_NO_PERMISSION("skin.no-permission"),
    SKIN_ON_COOLDOWN("skin.on-cooldown"),
    SKIN_NOT_FOUND("skin.not-found"),
    SKIN_LOOKUP_FAILED("skin.lookup-failed"),

    SKIN_SET_FOR_OTHER("skin.set-for-other"),
    SKIN_CLEARED_FOR_OTHER("skin.cleared-for-other"),
    SKIN_DROPPED("skin.dropped"),
    SKIN_PURGED("skin.purged"),
    SKIN_UNKNOWN_PLAYER("skin.unknown-player"),

    SKIN_INFO_HEADER("skin.info.header"),
    SKIN_INFO_SOURCE("skin.info.source"),
    SKIN_INFO_MODEL("skin.info.model"),
    SKIN_INFO_APPLIED("skin.info.applied"),
    SKIN_INFO_NONE("skin.info.none"),

    SKIN_USAGE("skin.usage");

    private final String key;

    SkinMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
