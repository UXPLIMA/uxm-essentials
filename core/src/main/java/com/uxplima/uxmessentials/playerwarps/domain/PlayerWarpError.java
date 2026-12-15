package com.uxplima.uxmessentials.playerwarps.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public enum PlayerWarpError {
    NOT_FOUND(PlayerwarpsMessageKey.PWARP_NOT_FOUND),

    NAME_TAKEN(PlayerwarpsMessageKey.PWARP_NAME_TAKEN),

    LIMIT_REACHED(PlayerwarpsMessageKey.PWARP_LIMIT_REACHED),

    NONE_SET(PlayerwarpsMessageKey.PWARP_NONE),

    NOT_PUBLIC(PlayerwarpsMessageKey.PWARP_NOT_PUBLIC),

    SUSPENDED(PlayerwarpsMessageKey.PWARP_SUSPENDED),

    BANNED(PlayerwarpsMessageKey.PWARP_BANNED),

    NOT_WHITELISTED(PlayerwarpsMessageKey.PWARP_NOT_WHITELISTED),

    RATE_LIMITED(PlayerwarpsMessageKey.PWARP_RATE_LIMITED),

    CANNOT_AFFORD(PlayerwarpsMessageKey.PWARP_CANNOT_AFFORD),

    UNSAFE_LOCATION(PlayerwarpsMessageKey.PWARP_UNSAFE),

    LOCKED(PlayerwarpsMessageKey.PWARP_LOCKED),

    WRONG_PASSWORD(PlayerwarpsMessageKey.PWARP_WRONG_PASSWORD),

    WORLD_BLACKLISTED(PlayerwarpsMessageKey.PWARP_WORLD_BLACKLISTED),

    RATING_INVALID(PlayerwarpsMessageKey.PWARP_RATING_INVALID),

    CANNOT_RATE_OWN(PlayerwarpsMessageKey.PWARP_CANNOT_RATE_OWN),

    NO_PERMISSION(PlayerwarpsMessageKey.PWARP_NO_PERMISSION),

    CURRENCY_LOCKED(PlayerwarpsMessageKey.PWARP_CURRENCY_LOCKED),

    INVALID_ROLE(PlayerwarpsMessageKey.PWARP_INVALID_ROLE),

    CANNOT_TARGET_OWNER(PlayerwarpsMessageKey.PWARP_CANNOT_TARGET_OWNER),

    WITHDRAW_FAILED(PlayerwarpsMessageKey.PWARP_WITHDRAW_FAILED),

    RESERVED_NAME(PlayerwarpsMessageKey.PWARP_RESERVED_NAME),

    SPONSORED_LOCKED(PlayerwarpsMessageKey.PWARP_SPONSORED_LOCKED),

    SPONSOR_COOLDOWN(PlayerwarpsMessageKey.PWARP_SPONSOR_COOLDOWN),

    SPONSOR_LIMIT(PlayerwarpsMessageKey.PWARP_SPONSOR_LIMIT),

    SPONSOR_FULL(PlayerwarpsMessageKey.PWARP_SPONSOR_FULL),
    TELEPORT_REFUSED(SharedMessageKey.COMMON_ACTION_VETOED),

    VETOED(SharedMessageKey.COMMON_ACTION_VETOED);

    private final MessageKey messageKey;

    PlayerWarpError(MessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public MessageKey messageKey() {
        return messageKey;
    }
}
