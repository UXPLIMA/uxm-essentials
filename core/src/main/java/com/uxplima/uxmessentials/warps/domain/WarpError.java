package com.uxplima.uxmessentials.warps.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public enum WarpError {
    NOT_FOUND(WarpsMessageKey.WARP_NOT_FOUND),

    NAME_TAKEN(WarpsMessageKey.WARP_NAME_TAKEN),

    NONE_SET(WarpsMessageKey.WARP_NONE),

    NO_PERMISSION(WarpsMessageKey.WARP_NO_PERMISSION),

    CANNOT_AFFORD(WarpsMessageKey.WARP_CANNOT_AFFORD),

    UNSAFE_LOCATION(WarpsMessageKey.WARP_UNSAFE),

    LOCKED(WarpsMessageKey.WARP_LOCKED),

    WRONG_PASSWORD(WarpsMessageKey.WARP_WRONG_PASSWORD),

    RATE_LIMITED(WarpsMessageKey.WARP_RATE_LIMITED),

    WORLD_BLACKLISTED(WarpsMessageKey.WARP_WORLD_BLACKLISTED),

    TELEPORT_REFUSED(SharedMessageKey.COMMON_ACTION_VETOED),

    INVALID_SERVER(WarpsMessageKey.WARP_SERVER_INVALID),

    VETOED(SharedMessageKey.COMMON_ACTION_VETOED);

    private final MessageKey messageKey;

    WarpError(MessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public MessageKey messageKey() {
        return messageKey;
    }
}
