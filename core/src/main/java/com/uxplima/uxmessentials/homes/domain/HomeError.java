package com.uxplima.uxmessentials.homes.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public enum HomeError {
    LIMIT_REACHED(HomesMessageKey.HOME_LIMIT_REACHED),

    NOT_FOUND(HomesMessageKey.HOME_NOT_FOUND),

    SLOT_TAKEN(HomesMessageKey.HOME_SLOT_TAKEN),

    SLOT_OUT_OF_RANGE(HomesMessageKey.HOME_SLOT_OUT_OF_RANGE),

    WORLD_DISABLED(HomesMessageKey.HOME_WORLD_DISABLED),

    UNSAFE_LOCATION(HomesMessageKey.HOME_UNSAFE_LOCATION),

    CANNOT_AFFORD(HomesMessageKey.HOME_CANNOT_AFFORD),

    NOT_ACCESSIBLE(HomesMessageKey.HOME_NOT_ACCESSIBLE),

    INVALID_SERVER(HomesMessageKey.HOME_SERVER_INVALID),

    VETOED(SharedMessageKey.COMMON_ACTION_VETOED),

    TELEPORT_REFUSED(SharedMessageKey.COMMON_ACTION_VETOED);

    private final MessageKey messageKey;

    HomeError(MessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public MessageKey messageKey() {
        return messageKey;
    }
}
