package com.uxplima.uxmessentials.kits.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public enum KitError {
    NOT_FOUND(KitsMessageKey.KIT_NOT_FOUND),

    ALREADY_EXISTS(KitsMessageKey.KIT_ALREADY_EXISTS),

    NONE_DEFINED(KitsMessageKey.KIT_NONE),

    NO_PERMISSION(KitsMessageKey.KIT_NO_PERMISSION),

    ON_COOLDOWN(KitsMessageKey.KIT_ON_COOLDOWN),

    ALREADY_CLAIMED(KitsMessageKey.KIT_ALREADY_CLAIMED),

    LOADING(KitsMessageKey.KIT_LOADING),

    REQUIREMENTS_NOT_MET(KitsMessageKey.KIT_REQUIREMENTS_NOT_MET),

    CANNOT_AFFORD(KitsMessageKey.KIT_CANNOT_AFFORD),

    UNAVAILABLE(KitsMessageKey.KIT_UNAVAILABLE),

    OUT_OF_STOCK(KitsMessageKey.KIT_OUT_OF_STOCK),

    CANCELLED(KitsMessageKey.KIT_CLAIM_CANCELLED),

    INVENTORY_FULL(KitsMessageKey.KIT_INVENTORY_FULL),
    VETOED(SharedMessageKey.COMMON_ACTION_VETOED),

    PLAYER_LEFT(KitsMessageKey.KIT_CLAIM_CANCELLED),

    FAILED(SharedMessageKey.COMMAND_ERROR);

    private final MessageKey messageKey;

    KitError(MessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public MessageKey messageKey() {
        return messageKey;
    }
}
